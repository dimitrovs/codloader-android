/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package dev.codloader.translate;

import dev.codloader.cod.CodModule;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstract interpretation over a routine to recover reference types — enough
 * to resolve invokevirtual vtable slots and instance-field slot operands,
 * which both depend on the receiver's static type. Not a verifier.
 */
public final class TypeFlow {

    public static final int INT = 0, LONG = 1, NULL = 2, REF = 3, UNINIT = 4, TOP = 5;

    public static final class Val {
        public final int sort;
        public final ClassInfo ref;       // REF to a class (null for arrays)
        public final String desc;         // array descriptor for REF arrays, e.g. "[I"
        public final int newPc;           // UNINIT id

        static final Val VINT = new Val(INT, null, null, -1);
        static final Val VLONG = new Val(LONG, null, null, -1);
        static final Val VNULL = new Val(NULL, null, null, -1);
        static final Val VTOP = new Val(TOP, null, null, -1);

        Val(int sort, ClassInfo ref, String desc, int newPc) {
            this.sort = sort; this.ref = ref; this.desc = desc; this.newPc = newPc;
        }

        static Val ref(ClassInfo c) { return new Val(REF, c, null, -1); }
        static Val array(String desc) { return new Val(REF, null, desc, -1); }
        static Val uninit(ClassInfo c, int pc) { return new Val(UNINIT, c, null, pc); }

        public boolean isWide() { return sort == LONG; }

        @Override public boolean equals(Object o) {
            if (!(o instanceof Val v)) return false;
            return sort == v.sort && ref == v.ref && newPc == v.newPc
                    && java.util.Objects.equals(desc, v.desc);
        }
        @Override public int hashCode() { return sort * 31 + (ref != null ? ref.hashCode() : 0); }
        @Override public String toString() {
            return switch (sort) {
                case INT -> "I"; case LONG -> "J"; case NULL -> "null"; case TOP -> "T";
                case UNINIT -> "uninit(" + (ref != null ? ref.fqn() : "?") + ")";
                default -> ref != null ? ref.fqn() : desc;
            };
        }
    }

    static final class State {
        Val[] locals;
        Val[] stack;
        int sp;

        State(int maxLocals, int maxStack) {
            locals = new Val[maxLocals];
            stack = new Val[maxStack];
        }

        State copy() {
            State s = new State(locals.length, stack.length);
            System.arraycopy(locals, 0, s.locals, 0, locals.length);
            System.arraycopy(stack, 0, s.stack, 0, sp);
            s.sp = sp;
            return s;
        }

        public int stackSize() { return sp; }

        void push(Val v) {
            if (sp >= stack.length) {
                Val[] n = new Val[stack.length * 2 + 4];
                System.arraycopy(stack, 0, n, 0, sp);
                stack = n;
            }
            stack[sp++] = v;
        }
        void pushWide() { push(Val.VLONG); push(Val.VTOP); }
        Val pop() { return stack[--sp]; }
        void popN(int n) { sp -= n; }
        Val peek(int depthFromTop) { return stack[sp - 1 - depthFromTop]; }
        void setLocal(int i, Val v) {
            if (i >= locals.length) {
                Val[] n = new Val[i + 4];
                System.arraycopy(locals, 0, n, 0, locals.length);
                locals = n;
            }
            locals[i] = v;
        }
        Val local(int i) { return i < locals.length ? locals[i] : null; }
    }

    private final World world;
    private final CodModule m;
    private final ClassInfo owner;
    private final CodModule.Routine routine;
    private final List<Insn> insns;
    private final Map<Integer, Integer> indexByPc = new HashMap<>();

    /** stack state BEFORE each instruction (by insn index). */
    public final State[] before;
    /** resolved targets, filled during flow. */
    public final ClassInfo.VSlot[] virtualTargets;
    public final ClassInfo[] receiverClasses;
    public final ClassInfo.FieldSlot[] fieldTargets;

    public TypeFlow(World world, CodModule m, ClassInfo owner, CodModule.Routine routine, List<Insn> insns) {
        this.world = world;
        this.m = m;
        this.owner = owner;
        this.routine = routine;
        this.insns = insns;
        this.before = new State[insns.size()];
        this.virtualTargets = new ClassInfo.VSlot[insns.size()];
        this.receiverClasses = new ClassInfo[insns.size()];
        this.fieldTargets = new ClassInfo.FieldSlot[insns.size()];
        this.nullReceiver = new boolean[insns.size()];
        for (int i = 0; i < insns.size(); i++) indexByPc.put(insns.get(i).pc, i);
    }

    public void run() {
        State init = new State(Math.max(routine.maxLocals + 8, 8), Math.max(routine.maxStack + 4, 8));
        int slot = 0;
        List<CodModule.TypeDesc> proto = routine.protoTypes;
        for (CodModule.TypeDesc t : proto) {
            Val v = valOf(t);
            init.setLocal(slot++, v);
            if (v.isWide()) init.setLocal(slot++, Val.VTOP);
        }
        ArrayDeque<Integer> work = new ArrayDeque<>();
        merge(0, init, work);

        // exception handler entries
        while (!work.isEmpty() || scheduleHandlers(work)) {
            int i = work.poll();
            State s = before[i].copy();
            try {
                step(i, s, work);
                nullReceiver[i] = false;
            } catch (NullReceiver e) {
                // every path seen so far reaches this instruction with a null receiver;
                // it is stepped again if a later merge brings a real type
                nullReceiver[i] = true;
            }
        }
    }

    /** Instructions whose receiver is null on every path: they can only throw at run time. */
    public final boolean[] nullReceiver;

    private static final class NullReceiver extends RuntimeException {
        NullReceiver() { super(null, null, false, false); }
    }

    /** Seed handler blocks: stack=[exception], locals merged over range. Re-run to fixpoint. */
    private boolean scheduleHandlers(ArrayDeque<Integer> work) {
        if (routine.handlers.isEmpty()) return false;
        int sizeBefore = work.size();
        for (CodModule.Handler h : routine.handlers) {
            ClassInfo cat = h.catchModOrd() == 255 ? throwable()
                    : world.resolve(m, h.catchModOrd(), h.catchClsOrd());
            State s = null;
            for (int i = 0; i < insns.size(); i++) {
                int pc = insns.get(i).pc;
                if (pc >= h.startPC() && pc < h.endPC() && before[i] != null) {
                    if (s == null) s = before[i].copy();
                    else mergeLocals(s, before[i]);
                }
            }
            if (s == null) continue;
            s.sp = 0;
            s.push(cat == null ? Val.array("Ljava/lang/Throwable;") : Val.ref(cat));
            Integer hi = indexByPc.get(h.handlerPC());
            if (hi != null) merge(hi, s, work);
        }
        return work.size() > sizeBefore;
    }

    private ClassInfo throwable() {
        return world.forceByFqn("java.lang.Throwable");
    }

    private Val valOf(CodModule.TypeDesc t) {
        switch (t.kind) {
            case 1: case 2: case 3: case 4: case 5: case 11: return Val.VINT;
            case 6: case 12: return Val.VLONG;
            case 7: case 9: return Val.ref(world.resolve(m, t.modOrdinal, t.classOrdinal));
            case 8: return Val.array(world.typeDescriptor(m, t));
            default: throw new IllegalStateException("param kind " + t.kind);
        }
    }

    private Val valOfDesc(String d) {
        return switch (d.charAt(0)) {
            case 'Z', 'B', 'C', 'S', 'I', 'F' -> Val.VINT;
            case 'J', 'D' -> Val.VLONG;
            case '[' -> Val.array(d);
            case 'L' -> {
                String fqn = d.substring(1, d.length() - 1).replace('/', '.');
                yield Val.ref(world.forceByFqn(fqn));
            }
            default -> throw new IllegalStateException(d);
        };
    }

    private void pushDesc(State s, String d) {
        switch (d.charAt(0)) {
            case 'V': return;
            case 'J', 'D': s.pushWide(); return;
            default: s.push(valOfDesc(d));
        }
    }

    private void merge(int index, State s, ArrayDeque<Integer> work) {
        State cur = before[index];
        if (cur == null) {
            before[index] = s.copy();
            work.add(index);
            return;
        }
        boolean changed = mergeInto(cur, s);
        if (changed) work.add(index);
    }

    private boolean mergeInto(State dst, State src) {
        boolean changed = false;
        if (src.sp != dst.sp) {
            // RIM code is javac output; stack depths at joins agree. If not, keep smaller.
            dst.sp = Math.min(dst.sp, src.sp);
            changed = true;
        }
        for (int i = 0; i < dst.sp; i++) {
            Val mv = mergeVal(dst.stack[i], src.stack[i]);
            if (!mv.equals(dst.stack[i])) { dst.stack[i] = mv; changed = true; }
        }
        int n = Math.max(dst.locals.length, src.locals.length);
        for (int i = 0; i < n; i++) {
            Val a = dst.local(i), b = src.local(i);
            Val mv = (a == null || b == null) ? null : mergeVal(a, b);
            if (!java.util.Objects.equals(mv, a)) { dst.setLocal(i, mv); changed = true; }
        }
        return changed;
    }

    private void mergeLocals(State dst, State src) {
        int n = Math.max(dst.locals.length, src.locals.length);
        for (int i = 0; i < n; i++) {
            Val a = dst.local(i), b = src.local(i);
            dst.setLocal(i, (a == null || b == null) ? null : mergeVal(a, b));
        }
    }

    private Val mergeVal(Val a, Val b) {
        if (a.equals(b)) return a;
        if (a.sort == NULL && b.sort == REF) return b;
        if (b.sort == NULL && a.sort == REF) return a;
        if (a.sort == REF && b.sort == REF) {
            if (a.ref != null && b.ref != null) {
                ClassInfo c = commonSuper(a.ref, b.ref);
                return c == null ? Val.array("Ljava/lang/Object;") : Val.ref(c);
            }
            if (a.desc != null && a.desc.equals(b.desc)) return a;
            return Val.array("Ljava/lang/Object;");
        }
        if (a.sort == b.sort) return a;
        return Val.VTOP;
    }

    private ClassInfo commonSuper(ClassInfo a, ClassInfo b) {
        for (ClassInfo x = a; x != null; x = x.superClass()) {
            for (ClassInfo y = b; y != null; y = y.superClass()) {
                if (x == y) return x;
            }
        }
        return null;
    }

    // ---------------- transfer function ----------------

    private void step(int index, State s, ArrayDeque<Integer> work) {
        Insn in = insns.get(index);
        boolean fallThrough = true;
        switch (in.op) {
            // isreal is a "top-of-stack is a float" annotation: runtime no-op
            case Op.ENTER: case Op.XENTER: case Op.ENTER_NARROW: case Op.ENTER_WIDE: case Op.XENTER_WIDE:
            case Op.SYNCH: case Op.SYNCH_STATIC: case Op.CLINIT_WAIT: case Op.CLINIT: case Op.CLINIT_LIB:
            case Op.NOP: case 0: case Op.ISREAL:
                break;

            case Op.ACONST_NULL: s.push(Val.VNULL); break;
            case Op.ICONST_0: case Op.ICONST_1: case Op.BIPUSH: case Op.SIPUSH: case Op.IIPUSH:
                s.push(Val.VINT); break;
            case Op.LIPUSH: s.pushWide(); break;
            case Op.LDC: case Op.LDC_UNICODE: case Op.LDC_NULLSTR:
                s.push(Val.ref(world.forceByFqn("java.lang.String"))); break;
            case Op.ARRAYINIT: s.push(Val.array("[" + primDesc(in.a))); break;
            case Op.STRINGARRAYINIT: s.push(Val.array("[Ljava/lang/String;")); break;

            case Op.ILOAD: case Op.ALOAD: case Op.LLOAD:
            case Op.ILOAD_WIDE: case Op.ALOAD_WIDE: case Op.LLOAD_WIDE: {
                loadLocal(s, in.op, in.a);
                break;
            }
            default:
                if (in.op >= Op.ILOAD_0 && in.op < Op.ILOAD_0 + 8) { s.push(Val.VINT); break; }
                if (in.op >= Op.ALOAD_0 && in.op < Op.ALOAD_0 + 8) {
                    Val v = s.local(in.op - Op.ALOAD_0);
                    s.push(v != null ? v : Val.VNULL);
                    break;
                }
                if (in.op >= Op.ISTORE_0 && in.op < Op.ISTORE_0 + 8) { s.pop(); s.setLocal(in.op - Op.ISTORE_0, Val.VINT); break; }
                if (in.op >= Op.ASTORE_0 && in.op < Op.ASTORE_0 + 8) { s.setLocal(in.op - Op.ASTORE_0, s.pop()); break; }
                fallThrough = transferRest(index, in, s, work);
        }
        if (fallThrough) {
            // branch targets
            if (in.target >= 0 && in.op != Op.CHECKCASTBRANCH && in.op != Op.CHECKCASTBRANCH_LIB
                    && in.op != Op.CHECKCASTBRANCH_ARRAY) {
                merge(indexByPc.get(in.target), s, work);
            }
            if (in.op == Op.GOTO || in.op == Op.GOTO_W) return;
            if (in.switchTargets != null) {
                for (int t : in.switchTargets) merge(indexByPc.get(t), s, work);
                if (in.defaultTarget >= 0) merge(indexByPc.get(in.defaultTarget), s, work);
                return;
            }
            if (index + 1 < insns.size()) merge(index + 1, s, work);
        }
    }

    private void loadLocal(State s, int op, int idx) {
        switch (op) {
            case Op.ILOAD: case Op.ILOAD_WIDE: s.push(Val.VINT); break;
            case Op.LLOAD: case Op.LLOAD_WIDE: s.pushWide(); break;
            default: {
                Val v = s.local(idx);
                s.push(v != null ? v : Val.VNULL);
            }
        }
    }

    /** Returns whether control continues past this instruction (fall-through or plain branch). */
    private boolean transferRest(int index, Insn in, State s, ArrayDeque<Integer> work) {
        switch (in.op) {
            case Op.ISTORE: case Op.ISTORE_WIDE: s.pop(); s.setLocal(in.a, Val.VINT); return true;
            case Op.ASTORE: case Op.ASTORE_WIDE: s.setLocal(in.a, s.pop()); return true;
            case Op.LSTORE: case Op.LSTORE_WIDE: s.popN(2); s.setLocal(in.a, Val.VLONG); s.setLocal(in.a + 1, Val.VTOP); return true;
            case Op.IINC: case Op.IINC_WIDE: return true;

            // ---- returns ----
            case Op.IRETURN: case Op.ARETURN: case Op.RETURN: case Op.CLINIT_RETURN: case Op.NOENTER_RETURN:
            case Op.IRETURN_BIPUSH: case Op.IRETURN_SIPUSH: case Op.IRETURN_IIPUSH: case Op.LRETURN:
            case Op.IRETURN_FIELD: case Op.IRETURN_FIELD_WIDE: case Op.ARETURN_FIELD: case Op.ARETURN_FIELD_WIDE:
            case Op.PUTFIELD_RETURN: case Op.PUTFIELD_RETURN_WIDE:
            case Op.ATHROW: case Op.HALT: case Op.THREADDEATH:
            case Op.JUMPSPECIAL: case Op.JUMPSPECIAL_LIB:
                if (in.op == Op.IRETURN_FIELD || in.op == Op.IRETURN_FIELD_WIDE
                        || in.op == Op.ARETURN_FIELD || in.op == Op.ARETURN_FIELD_WIDE) {
                    resolveThisField(index, in);
                }
                if (in.op == Op.PUTFIELD_RETURN || in.op == Op.PUTFIELD_RETURN_WIDE) {
                    resolveThisField(index, in);
                }
                return false;

            // ---- instance fields ----
            case Op.GETFIELD: case Op.GETFIELD_WIDE: case Op.LGETFIELD: case Op.LGETFIELD_WIDE: {
                Val recv = s.pop();
                String d = resolveField(index, in, recv);
                pushDesc(s, erase(d));
                return true;
            }
            case Op.ALOAD_0_GETFIELD: case Op.ALOAD_0_GETFIELD_WIDE: {
                String d = resolveField(index, in, s.local(0));
                pushDesc(s, erase(d));
                return true;
            }
            case Op.PUTFIELD: case Op.PUTFIELD_WIDE: {
                s.pop();
                Val recv = s.pop();
                resolveField(index, in, recv);
                return true;
            }
            case Op.LPUTFIELD: case Op.LPUTFIELD_WIDE: {
                s.popN(2);
                Val recv = s.pop();
                resolveField(index, in, recv);
                return true;
            }

            // ---- statics ----
            case Op.GETSTATIC: case Op.GETSTATIC_LIB: {
                pushDesc(s, erase(staticDesc(in)));
                return true;
            }
            case Op.LGETSTATIC: case Op.LGETSTATIC_LIB: s.pushWide(); return true;
            case Op.PUTSTATIC: case Op.PUTSTATIC_LIB: s.pop(); return true;
            case Op.LPUTSTATIC: case Op.LPUTSTATIC_LIB: s.popN(2); return true;

            // ---- arithmetic / conversions ----
            case Op.I2B: case Op.I2S: case Op.I2C: case Op.INEG: return true;
            case Op.I2L: s.pop(); s.pushWide(); return true;
            case Op.L2I: s.popN(2); s.push(Val.VINT); return true;
            case Op.LNEG: return true;
            case Op.IADD: case Op.ISUB: case Op.IMUL: case Op.IDIV: case Op.IREM:
            case Op.IAND: case Op.IOR: case Op.IXOR: case Op.ISHL: case Op.ISHR: case Op.IUSHR:
                s.pop(); return true;
            case Op.LADD: case Op.LSUB: case Op.LMUL: case Op.LDIV: case Op.LREM:
            case Op.LAND: case Op.LOR: case Op.LXOR:
                s.popN(2); return true;
            case Op.LSHL: case Op.LSHR: case Op.LUSHR: s.pop(); return true;
            case Op.LCMP: s.popN(4); s.push(Val.VINT); return true;

            // extended float/double page
            case Op.FADD: case Op.FSUB: case Op.FMUL: case Op.FDIV: case Op.FREM: s.pop(); return true;
            case Op.DADD: case Op.DSUB: case Op.DMUL: case Op.DDIV: case Op.DREM: s.popN(2); return true;
            case Op.FNEG: case Op.DNEG: return true;
            case Op.I2F: case Op.F2I: return true;
            case Op.I2D: case Op.F2L: case Op.F2D: s.pop(); s.pushWide(); return true;
            case Op.L2F: case Op.D2I: case Op.D2F: s.popN(2); s.push(Val.VINT); return true;
            case Op.L2D: case Op.D2L: return true;
            case Op.FCMPL: case Op.FCMPG: s.popN(2); s.push(Val.VINT); return true;
            case Op.DCMPL: case Op.DCMPG: s.popN(4); s.push(Val.VINT); return true;

            // ---- branches ----
            case Op.IFEQ: case Op.IFNE: case Op.IFGT: case Op.IFGE: case Op.IFLT: case Op.IFLE:
            case Op.IFNULL: case Op.IFNONNULL:
                s.pop(); return true;
            case Op.IF_ICMPEQ: case Op.IF_ICMPNE: case Op.IF_ICMPGT: case Op.IF_ICMPGE:
            case Op.IF_ICMPLT: case Op.IF_ICMPLE: case Op.IF_ACMPEQ: case Op.IF_ACMPNE:
                s.popN(2); return true;
            case Op.GOTO: case Op.GOTO_W: return true;
            case Op.TABLESWITCH: case Op.LOOKUPSWITCH: case Op.LOOKUPSWITCH_SHORT:
                s.pop(); return true;

            // ---- arrays ----
            case Op.NEWARRAY: s.pop(); s.push(Val.array("[" + primDesc(in.a))); return true;
            case Op.NEWARRAY_OBJECT: case Op.NEWARRAY_OBJECT_LIB:
                s.pop(); s.push(Val.array("[L" + in.classRef.internalName() + ";")); return true;
            case Op.MULTIANEWARRAY: {
                s.popN(in.a);
                s.push(Val.array("[".repeat(Math.max(1, in.b)) + primDesc(in.c)));
                return true;
            }
            case Op.MULTIANEWARRAY_OBJECT: case Op.MULTIANEWARRAY_OBJECT_LIB: {
                s.popN(in.a);
                s.push(Val.array("[".repeat(Math.max(1, in.b)) + "L" + in.classRef.internalName() + ";"));
                return true;
            }
            case Op.ARRAYLENGTH: s.pop(); s.push(Val.VINT); return true;
            case Op.BALOAD: case Op.SALOAD: case Op.CALOAD: case Op.IALOAD:
                s.popN(2); s.push(Val.VINT); return true;
            case Op.LALOAD: s.popN(2); s.pushWide(); return true;
            case Op.AALOAD: {
                s.pop();
                Val arr = s.pop();
                if (arr.sort == REF && arr.desc != null && arr.desc.startsWith("[")) {
                    pushDesc(s, arr.desc.substring(1));
                } else {
                    s.push(Val.array("Ljava/lang/Object;"));
                }
                return true;
            }
            case Op.BASTORE: case Op.CASTORE: case Op.SASTORE: case Op.IASTORE: case Op.AASTORE:
                s.popN(3); return true;
            case Op.LASTORE: s.popN(4); return true;

            // ---- objects ----
            case Op.NEW: case Op.NEW_LIB: s.push(Val.uninit(in.classRef, in.pc)); return true;
            case Op.INSTANCEOF: case Op.INSTANCEOF_LIB:
            case Op.INSTANCEOF_ARRAYOBJECT: case Op.INSTANCEOF_ARRAYOBJECT_LIB:
            case Op.INSTANCEOF_ARRAY:
                s.pop(); s.push(Val.VINT); return true;
            case Op.CHECKCAST: case Op.CHECKCAST_LIB: {
                s.pop(); s.push(Val.ref(in.classRef)); return true;
            }
            case Op.CHECKCAST_ARRAYOBJECT: case Op.CHECKCAST_ARRAYOBJECT_LIB: {
                s.pop();
                s.push(Val.array("[".repeat(Math.max(1, in.a)) + "L" + in.classRef.internalName() + ";"));
                return true;
            }
            case Op.CHECKCAST_ARRAY: {
                s.pop(); s.push(Val.array("[" + primDesc(in.a))); return true;
            }
            case Op.CHECKCASTBRANCH: case Op.CHECKCASTBRANCH_LIB: {
                // branch taken: value popped; fall-through: value cast to class
                State taken = s.copy();
                taken.pop();
                merge(indexByPc.get(in.target), taken, work);
                s.pop();
                s.push(Val.ref(in.classRef));
                return true;   // fall-through continues with cast value
            }
            case Op.CHECKCASTBRANCH_ARRAY: {
                State taken = s.copy();
                taken.pop();
                merge(indexByPc.get(in.target), taken, work);
                s.pop();
                s.push(Val.array("[" + primDesc(in.a)));
                return true;
            }
            case Op.MONITORENTER: case Op.MONITOREXIT: s.pop(); return true;

            // ---- stack ----
            case Op.POP: s.pop(); return true;
            case Op.POP2: s.popN(2); return true;
            case Op.DUP: s.push(s.peek(0)); return true;
            case Op.DUP2: { Val a = s.peek(1), b = s.peek(0); s.push(a); s.push(b); return true; }
            case Op.DUP_X1: {
                Val a = s.pop(), b = s.pop();
                s.push(a); s.push(b); s.push(a);
                return true;
            }
            case Op.DUP_X2: {
                Val a = s.pop(), b = s.pop(), c = s.pop();
                s.push(a); s.push(c); s.push(b); s.push(a);
                return true;
            }
            case Op.DUP2_X1: {
                Val a = s.pop(), b = s.pop(), c = s.pop();
                s.push(b); s.push(a); s.push(c); s.push(b); s.push(a);
                return true;
            }
            case Op.DUP2_X2: {
                Val a = s.pop(), b = s.pop(), c = s.pop(), d = s.pop();
                s.push(b); s.push(a); s.push(d); s.push(c); s.push(b); s.push(a);
                return true;
            }
            case Op.SWAP: {
                Val a = s.pop(), b = s.pop();
                s.push(a); s.push(b);
                return true;
            }
            case Op.STRINGLENGTH: s.pop(); s.push(Val.VINT); return true;
            case Op.STRINGALOAD: s.popN(2); s.push(Val.VINT); return true;

            // ---- invokes ----
            case Op.INVOKEVIRTUAL: case Op.INVOKEVIRTUAL_SHORT: {
                if (in.member != null) {
                    String d = world.memberDesc(m, in.member, false);
                    s.popN(argSlots(d) + 1);
                    pushDesc(s, erase(retOf(d)));
                } else {
                    int slots = in.argCount;
                    Val recv = s.peek(slots - 1);
                    ClassInfo rc = receiverClass(recv, in);
                    ClassInfo.VSlot v = rc.vslot(in.vtIndex);
                    if (argSlots(v.desc) + 1 != slots) {
                        throw new IllegalStateException("arg slot mismatch calling " + rc.fqn() + "." + v.name
                                + v.desc + ": operand says " + slots + " at pc " + in.pc
                                + " in " + owner.fqn() + "." + routine.name);
                    }
                    virtualTargets[index] = v;
                    receiverClasses[index] = rc;
                    s.popN(slots);
                    pushDesc(s, erase(retOf(v.desc)));
                }
                return true;
            }
            case Op.INVOKEINTERFACE: {
                String d = world.methodDescriptor(m, m.typeList(in.iface.protoTypeListOff),
                        m.firstType(in.iface.returnTypeListOff), true);
                s.popN(argSlots(d) + 1);
                pushDesc(s, erase(retOf(d)));
                return true;
            }
            case Op.INVOKESPECIAL: case Op.INVOKENONVIRTUAL:
            case Op.INVOKESPECIAL_LIB: case Op.INVOKENONVIRTUAL_LIB: {
                String d = in.member != null
                        ? world.memberDesc(m, in.member, false)
                        : world.methodDescriptor(in.routine.owner.module, in.routine.protoTypes, in.routine.returnType, true);
                int n = argSlots(d);
                s.popN(n);
                Val recv = s.pop();
                if (recv.sort == UNINIT) initialize(s, recv);
                pushDesc(s, erase(retOf(d)));
                return true;
            }
            case Op.INVOKESTATIC: case Op.INVOKESTATIC_LIB: {
                String d = in.member != null
                        ? world.memberDesc(m, in.member, true)
                        : world.methodDescriptor(in.routine.owner.module, in.routine.protoTypes, in.routine.returnType, false);
                s.popN(argSlots(d));
                pushDesc(s, erase(retOf(d)));
                return true;
            }
            case Op.IINVOKENATIVE: case Op.INVOKENATIVE: case Op.LINVOKENATIVE:
                throw new IllegalStateException("invokenative in app code");

            default:
                throw new IllegalStateException("typeflow: unhandled op " + in.op + " (" + Op.NAMES[in.op] + ")");
        }
    }

    private void initialize(State s, Val uninit) {
        Val init = Val.ref(uninit.ref);
        for (int i = 0; i < s.sp; i++) if (uninit.equals(s.stack[i])) s.stack[i] = init;
        for (int i = 0; i < s.locals.length; i++) if (uninit.equals(s.locals[i])) s.locals[i] = init;
    }

    private ClassInfo receiverClass(Val recv, Insn in) {
        if (recv.sort == REF && recv.ref != null) return recv.ref;
        if (recv.sort == REF && recv.desc != null) return world.forceByFqn("java.lang.Object");
        if (recv.sort == UNINIT && recv.ref != null) return recv.ref;
        if (recv.sort == NULL) throw new NullReceiver();
        throw new IllegalStateException("invokevirtual slot " + in.vtIndex + " on non-class receiver " + recv
                + " at pc " + in.pc + " in " + owner.fqn() + "." + routine.name);
    }

    private String resolveField(int index, Insn in, Val recv) {
        if (in.member != null) return world.memberFieldDesc(in.member.classRef.moduleOrdinal == 0 ? m : m, in.member);
        if (in.fieldSlot != null) {
            fieldTargets[index] = in.fieldSlot;
            return in.fieldSlot.desc;
        }
        ClassInfo rc;
        if (recv != null && (recv.sort == REF || recv.sort == UNINIT) && recv.ref != null) rc = recv.ref;
        else if (recv != null && recv.sort == NULL) throw new NullReceiver();
        else throw new IllegalStateException("field slot " + in.a + " on receiver " + recv
                + " at pc " + in.pc + " in " + owner.fqn() + "." + routine.name);
        ClassInfo.FieldSlot fs = rc.fieldAtSlot(in.a);
        if (fs == null) throw new IllegalStateException("no field slot " + in.a + " in " + rc.fqn()
                + " at pc " + in.pc + " in " + owner.fqn() + "." + routine.name);
        fieldTargets[index] = fs;
        return fs.desc;
    }

    private void resolveThisField(int index, Insn in) {
        if (in.member != null || in.fieldSlot != null) {
            if (in.fieldSlot != null) fieldTargets[index] = in.fieldSlot;
            return;
        }
        ClassInfo.FieldSlot fs = owner.fieldAtSlot(in.a);
        if (fs == null) throw new IllegalStateException("no field slot " + in.a + " in " + owner.fqn());
        fieldTargets[index] = fs;
    }

    private String staticDesc(Insn in) {
        if (in.member != null) return world.memberFieldDesc(m, in.member);
        CodModule om = in.staticFieldOwner.module;
        return world.typeDescriptor(om, in.staticField.type);
    }

    static String primDesc(int kind) {
        return switch (kind) {
            case 1 -> "Z"; case 2 -> "B"; case 3 -> "C"; case 4 -> "S";
            case 5 -> "I"; case 6 -> "J"; case 11 -> "F"; case 12 -> "D";
            default -> throw new IllegalStateException("prim kind " + kind);
        };
    }

    /** Erase float/double to int/long (app-internal value model). Leaves class names alone. */
    static String erase(String desc) {
        int i = 0;
        while (i < desc.length() && desc.charAt(i) == '[') i++;
        if (i + 1 == desc.length()) {
            char c = desc.charAt(i);
            if (c == 'F') return desc.substring(0, i) + "I";
            if (c == 'D') return desc.substring(0, i) + "J";
        }
        return desc;
    }

    /** Erase every parameter/return type of a method descriptor. */
    static String eraseMethod(String desc) {
        StringBuilder sb = new StringBuilder("(");
        for (String p : paramDescs(desc)) sb.append(erase(p));
        sb.append(')').append(erase(retOf(desc)));
        return sb.toString();
    }

    static List<String> paramDescs(String methodDesc) {
        List<String> out = new ArrayList<>();
        int i = 1;
        while (methodDesc.charAt(i) != ')') {
            int start = i;
            while (methodDesc.charAt(i) == '[') i++;
            if (methodDesc.charAt(i) == 'L') i = methodDesc.indexOf(';', i);
            i++;
            out.add(methodDesc.substring(start, i));
        }
        return out;
    }

    static String retOf(String methodDesc) {
        return methodDesc.substring(methodDesc.lastIndexOf(')') + 1);
    }

    static int argSlots(String methodDesc) {
        int n = 0;
        int i = 1;
        while (methodDesc.charAt(i) != ')') {
            char c = methodDesc.charAt(i);
            if (c == 'J' || c == 'D') n += 2; else n += 1;
            while (methodDesc.charAt(i) == '[') i++;
            if (methodDesc.charAt(i) == 'L') i = methodDesc.indexOf(';', i);
            i++;
        }
        return n;
    }
}
