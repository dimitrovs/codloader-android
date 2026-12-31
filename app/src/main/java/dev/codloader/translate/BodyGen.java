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
import dev.codloader.runtime.Rt;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Generates the JVM body of one translated routine. */
final class BodyGen implements Opcodes {

    private final World w;
    private final ClassInfo ci;
    private final CodModule m;
    private final CodModule.Routine r;
    private final List<Insn> insns;
    private final TypeFlow flow;
    private final MethodVisitor mv;
    private final String myDesc;
    private final String myName;
    private final Map<Integer, Label> labels = new HashMap<>();
    private int scratch;

    BodyGen(World w, ClassInfo ci, CodModule m, CodModule.Routine r, List<Insn> insns,
            TypeFlow flow, MethodVisitor mv, String myDesc, String myName) {
        this.w = w;
        this.ci = ci;
        this.m = m;
        this.r = r;
        this.insns = insns;
        this.flow = flow;
        this.mv = mv;
        this.myDesc = myDesc;
        this.myName = myName;
    }

    void run() {
        collectLabels();
        computeScratch();
        boolean sync = false;
        for (CodModule.Handler h : r.handlers) {
            Label ls = label(h.startPC()), le = label(h.endPC()), lh = label(h.handlerPC());
            String type = h.catchModOrd() == 255 ? null
                    : world(h).internalName();
            mv.visitTryCatchBlock(ls, le, lh, type);
        }
        for (int i = 0; i < insns.size(); i++) {
            Insn in = insns.get(i);
            Label l = labels.get(in.pc);
            if (l != null) mv.visitLabel(l);
            if (flow.before[i] == null) {
                // unreachable (e.g. code after athrow targeted by nothing): emit nothing
                continue;
            }
            if (flow.nullReceiver[i]) {
                // the receiver is null on every path: the original throws here
                mv.visitTypeInsn(NEW, "java/lang/NullPointerException");
                mv.visitInsn(DUP);
                mv.visitMethodInsn(INVOKESPECIAL, "java/lang/NullPointerException", "<init>", "()V", false);
                mv.visitInsn(ATHROW);
                continue;
            }
            emit(i, in);
        }
        Label end = labels.get(r.codeLength);
        if (end != null) mv.visitLabel(end);
    }

    private ClassInfo world(CodModule.Handler h) {
        ClassInfo c = w.resolve(m, h.catchModOrd(), h.catchClsOrd());
        if (c == null) throw new IllegalStateException("bad catch type");
        return c;
    }

    private void collectLabels() {
        for (Insn in : insns) {
            if (in.target >= 0) label(in.target);
            if (in.switchTargets != null) for (int t : in.switchTargets) label(t);
            if (in.defaultTarget >= 0) label(in.defaultTarget);
        }
        for (CodModule.Handler h : r.handlers) {
            label(h.startPC());
            label(h.endPC());
            label(h.handlerPC());
        }
    }

    private Label label(int pc) {
        return labels.computeIfAbsent(pc, k -> new Label());
    }

    private void computeScratch() {
        int max = 0;
        for (CodModule.TypeDesc t : r.protoTypes) max += (t.kind == 6 || t.kind == 12) ? 2 : 1;
        for (Insn in : insns) {
            switch (in.op) {
                case Op.ILOAD: case Op.ALOAD: case Op.ISTORE: case Op.ASTORE:
                case Op.ILOAD_WIDE: case Op.ALOAD_WIDE: case Op.ISTORE_WIDE: case Op.ASTORE_WIDE:
                case Op.IINC: case Op.IINC_WIDE:
                    max = Math.max(max, in.a + 1); break;
                case Op.LLOAD: case Op.LSTORE: case Op.LLOAD_WIDE: case Op.LSTORE_WIDE:
                    max = Math.max(max, in.a + 2); break;
                default:
                    if (in.op >= Op.ILOAD_0 && in.op < Op.ILOAD_0 + 8) max = Math.max(max, in.op - Op.ILOAD_0 + 1);
                    if (in.op >= Op.ALOAD_0 && in.op < Op.ALOAD_0 + 8) max = Math.max(max, in.op - Op.ALOAD_0 + 1);
                    if (in.op >= Op.ISTORE_0 && in.op < Op.ISTORE_0 + 8) max = Math.max(max, in.op - Op.ISTORE_0 + 1);
                    if (in.op >= Op.ASTORE_0 && in.op < Op.ASTORE_0 + 8) max = Math.max(max, in.op - Op.ASTORE_0 + 1);
            }
        }
        scratch = max + 2;
    }

    private void emit(int i, Insn in) {
        switch (in.op) {
            // ---- frame / sync / clinit: structural no-ops ----
            case Op.ENTER: case Op.XENTER: case Op.ENTER_NARROW: case Op.ENTER_WIDE: case Op.XENTER_WIDE:
            case Op.CLINIT_WAIT: case Op.CLINIT: case Op.CLINIT_LIB: case Op.NOP: case 0:
                break;
            case Op.SYNCH: case Op.SYNCH_STATIC:
                // synchronized methods: RIM releases on return implicitly. We rely on the
                // method being effectively synchronized; emitting monitorenter without a
                // guaranteed exit is worse. Treat as no-op (single-threaded event model).
                break;

            // ---- constants ----
            case Op.ACONST_NULL: mv.visitInsn(ACONST_NULL); break;
            case Op.ICONST_0: mv.visitInsn(ICONST_0); break;
            case Op.ICONST_1: mv.visitInsn(ICONST_1); break;
            case Op.BIPUSH: case Op.SIPUSH: case Op.IIPUSH: pushInt((int) in.lconst); break;
            case Op.LIPUSH: mv.visitLdcInsn(in.lconst); break;
            case Op.LDC: case Op.LDC_UNICODE: mv.visitLdcInsn(in.str); break;
            case Op.LDC_NULLSTR: mv.visitLdcInsn(""); break;
            case Op.ISREAL: break;   // float-type annotation marker, no runtime effect

            case Op.ARRAYINIT: {
                String key = m.fileName + "#" + r.codeOffset + "#" + in.pc;
                Rt.registerBlob(key, in.blob);
                mv.visitLdcInsn(key);
                String md = switch (in.a) {
                    case 1 -> "(Ljava/lang/String;)[Z";
                    case 2 -> "(Ljava/lang/String;)[B";
                    case 3 -> "(Ljava/lang/String;)[C";
                    case 4 -> "(Ljava/lang/String;)[S";
                    case 5, 11 -> "(Ljava/lang/String;)[I";
                    case 6, 12 -> "(Ljava/lang/String;)[J";
                    default -> throw new IllegalStateException("arrayinit kind " + in.a);
                };
                String mn = switch (in.a) {
                    case 1 -> "arrayZ"; case 2 -> "arrayB"; case 3 -> "arrayC";
                    case 4 -> "arrayS"; case 5, 11 -> "arrayI"; default -> "arrayJ";
                };
                mv.visitMethodInsn(INVOKESTATIC, Emitter.RT, mn, md, false);
                break;
            }
            case Op.STRINGARRAYINIT: {
                String key = m.fileName + "#" + r.codeOffset + "#" + in.pc;
                Rt.registerStrings(key, in.strs);
                mv.visitLdcInsn(key);
                mv.visitMethodInsn(INVOKESTATIC, Emitter.RT, "arrayStr", "(Ljava/lang/String;)[Ljava/lang/String;", false);
                break;
            }

            // ---- locals ----
            case Op.ILOAD: case Op.ILOAD_WIDE: mv.visitVarInsn(ILOAD, in.a); break;
            case Op.ALOAD: case Op.ALOAD_WIDE: mv.visitVarInsn(ALOAD, in.a); break;
            case Op.LLOAD: case Op.LLOAD_WIDE: mv.visitVarInsn(LLOAD, in.a); break;
            case Op.ISTORE: case Op.ISTORE_WIDE: mv.visitVarInsn(ISTORE, in.a); break;
            case Op.ASTORE: case Op.ASTORE_WIDE: mv.visitVarInsn(ASTORE, in.a); break;
            case Op.LSTORE: case Op.LSTORE_WIDE: mv.visitVarInsn(LSTORE, in.a); break;
            case Op.IINC: case Op.IINC_WIDE: mv.visitIincInsn(in.a, (int) in.lconst); break;

            // ---- returns ----
            case Op.RETURN: case Op.CLINIT_RETURN: case Op.NOENTER_RETURN: mv.visitInsn(RETURN); break;
            case Op.IRETURN: emitIReturn(); break;
            case Op.ARETURN: mv.visitInsn(ARETURN); break;
            case Op.LRETURN: emitLReturn(); break;
            case Op.IRETURN_BIPUSH: case Op.IRETURN_SIPUSH: case Op.IRETURN_IIPUSH:
                pushInt((int) in.lconst); emitIReturn(); break;
            case Op.IRETURN_FIELD: case Op.IRETURN_FIELD_WIDE: {
                emitThisFieldLoad(i, in);
                emitIReturn();
                break;
            }
            case Op.ARETURN_FIELD: case Op.ARETURN_FIELD_WIDE: {
                emitThisFieldLoad(i, in);
                mv.visitInsn(ARETURN);
                break;
            }
            case Op.PUTFIELD_RETURN: case Op.PUTFIELD_RETURN_WIDE: {
                // setter idiom: this.field = arg in local 1; return. (When the stack
                // is non-empty, the value comes from the stack instead.)
                ClassInfo.FieldSlot fs = flow.fieldTargets[i];
                // a field named through the fixup table (inherited from another module)
                String realDesc = fs != null ? fs.desc : w.memberFieldDesc(m, in.member);
                String d = TypeFlow.erase(realDesc);
                boolean wide = d.equals("J");
                boolean fromStack = flow.before[i] != null && flow.before[i].stackSize() > 0;
                if (fromStack) {
                    if (wide) {
                        mv.visitVarInsn(LSTORE, scratch);
                        mv.visitVarInsn(ALOAD, 0);
                        mv.visitVarInsn(LLOAD, scratch);
                    } else {
                        mv.visitVarInsn(ALOAD, 0);
                        mv.visitInsn(SWAP);
                    }
                } else {
                    mv.visitVarInsn(ALOAD, 0);
                    switch (d.charAt(0)) {
                        case 'J' -> mv.visitVarInsn(LLOAD, 1);
                        case 'L', '[' -> mv.visitVarInsn(ALOAD, 1);
                        default -> mv.visitVarInsn(ILOAD, 1);
                    }
                }
                if (fs != null) {
                    mv.visitFieldInsn(PUTFIELD, fs.owner.internalName(), fs.field.name, d);
                } else {
                    ClassInfo fo = w.resolve(m, in.member.classRef);
                    convertBeforeStore(fo, realDesc);
                    mv.visitFieldInsn(PUTFIELD, fo.internalName(), in.member.name, fo.isApp ? d : realDesc);
                }
                mv.visitInsn(RETURN);
                break;
            }

            // ---- instance fields ----
            case Op.GETFIELD: case Op.GETFIELD_WIDE: case Op.LGETFIELD: case Op.LGETFIELD_WIDE:
                emitGetField(i, in, false);
                break;
            case Op.ALOAD_0_GETFIELD: case Op.ALOAD_0_GETFIELD_WIDE:
                mv.visitVarInsn(ALOAD, 0);
                emitGetField(i, in, false);
                break;
            case Op.PUTFIELD: case Op.PUTFIELD_WIDE: case Op.LPUTFIELD: case Op.LPUTFIELD_WIDE:
                emitPutField(i, in);
                break;

            // ---- statics ----
            case Op.GETSTATIC: case Op.LGETSTATIC: case Op.GETSTATIC_LIB: case Op.LGETSTATIC_LIB:
                emitGetStatic(in);
                break;
            case Op.PUTSTATIC: case Op.LPUTSTATIC: case Op.PUTSTATIC_LIB: case Op.LPUTSTATIC_LIB:
                emitPutStatic(in);
                break;

            // ---- arithmetic / conversions ----
            case Op.I2B: mv.visitInsn(I2B); break;
            case Op.I2S: mv.visitInsn(I2S); break;
            case Op.I2C: mv.visitInsn(I2C); break;
            case Op.I2L: mv.visitInsn(I2L); break;
            case Op.L2I: mv.visitInsn(L2I); break;
            case Op.INEG: mv.visitInsn(INEG); break;
            case Op.LNEG: mv.visitInsn(LNEG); break;
            case Op.IADD: mv.visitInsn(IADD); break;
            case Op.LADD: mv.visitInsn(LADD); break;
            case Op.ISUB: mv.visitInsn(ISUB); break;
            case Op.LSUB: mv.visitInsn(LSUB); break;
            case Op.IMUL: mv.visitInsn(IMUL); break;
            case Op.LMUL: mv.visitInsn(LMUL); break;
            case Op.IDIV: mv.visitInsn(IDIV); break;
            case Op.LDIV: mv.visitInsn(LDIV); break;
            case Op.IREM: mv.visitInsn(IREM); break;
            case Op.LREM: mv.visitInsn(LREM); break;
            case Op.IAND: mv.visitInsn(IAND); break;
            case Op.LAND: mv.visitInsn(LAND); break;
            case Op.IOR: mv.visitInsn(IOR); break;
            case Op.LOR: mv.visitInsn(LOR); break;
            case Op.IXOR: mv.visitInsn(IXOR); break;
            case Op.LXOR: mv.visitInsn(LXOR); break;
            case Op.ISHL: mv.visitInsn(ISHL); break;
            case Op.LSHL: mv.visitInsn(LSHL); break;
            case Op.ISHR: mv.visitInsn(ISHR); break;
            case Op.LSHR: mv.visitInsn(LSHR); break;
            case Op.IUSHR: mv.visitInsn(IUSHR); break;
            case Op.LUSHR: mv.visitInsn(LUSHR); break;
            case Op.LCMP: mv.visitInsn(LCMP); break;

            // extended page via Rt helpers
            case Op.FADD: rt2("fadd", "(II)I"); break;
            case Op.FSUB: rt2("fsub", "(II)I"); break;
            case Op.FMUL: rt2("fmul", "(II)I"); break;
            case Op.FDIV: rt2("fdiv", "(II)I"); break;
            case Op.FREM: rt2("frem", "(II)I"); break;
            case Op.FNEG: rt2("fneg", "(I)I"); break;
            case Op.DADD: rt2("dadd", "(JJ)J"); break;
            case Op.DSUB: rt2("dsub", "(JJ)J"); break;
            case Op.DMUL: rt2("dmul", "(JJ)J"); break;
            case Op.DDIV: rt2("ddiv", "(JJ)J"); break;
            case Op.DREM: rt2("drem", "(JJ)J"); break;
            case Op.DNEG: rt2("dneg", "(J)J"); break;
            case Op.I2F: rt2("i2f", "(I)I"); break;
            case Op.I2D: rt2("i2d", "(I)J"); break;
            case Op.L2F: rt2("l2f", "(J)I"); break;
            case Op.L2D: rt2("l2d", "(J)J"); break;
            case Op.F2I: rt2("f2i", "(I)I"); break;
            case Op.F2L: rt2("f2l", "(I)J"); break;
            case Op.F2D: rt2("f2d", "(I)J"); break;
            case Op.D2I: rt2("d2i", "(J)I"); break;
            case Op.D2L: rt2("d2l", "(J)J"); break;
            case Op.D2F: rt2("d2f", "(J)I"); break;
            case Op.FCMPL: rt2("fcmpl", "(II)I"); break;
            case Op.FCMPG: rt2("fcmpg", "(II)I"); break;
            case Op.DCMPL: rt2("dcmpl", "(JJ)I"); break;
            case Op.DCMPG: rt2("dcmpg", "(JJ)I"); break;

            // ---- branches ----
            case Op.IFEQ: mv.visitJumpInsn(IFEQ, label(in.target)); break;
            case Op.IFNE: mv.visitJumpInsn(IFNE, label(in.target)); break;
            case Op.IFGT: mv.visitJumpInsn(IFGT, label(in.target)); break;
            case Op.IFGE: mv.visitJumpInsn(IFGE, label(in.target)); break;
            case Op.IFLT: mv.visitJumpInsn(IFLT, label(in.target)); break;
            case Op.IFLE: mv.visitJumpInsn(IFLE, label(in.target)); break;
            case Op.IFNULL: mv.visitJumpInsn(IFNULL, label(in.target)); break;
            case Op.IFNONNULL: mv.visitJumpInsn(IFNONNULL, label(in.target)); break;
            case Op.IF_ICMPEQ: mv.visitJumpInsn(IF_ICMPEQ, label(in.target)); break;
            case Op.IF_ICMPNE: mv.visitJumpInsn(IF_ICMPNE, label(in.target)); break;
            case Op.IF_ICMPGT: mv.visitJumpInsn(IF_ICMPGT, label(in.target)); break;
            case Op.IF_ICMPGE: mv.visitJumpInsn(IF_ICMPGE, label(in.target)); break;
            case Op.IF_ICMPLT: mv.visitJumpInsn(IF_ICMPLT, label(in.target)); break;
            case Op.IF_ICMPLE: mv.visitJumpInsn(IF_ICMPLE, label(in.target)); break;
            case Op.IF_ACMPEQ: mv.visitJumpInsn(IF_ACMPEQ, label(in.target)); break;
            case Op.IF_ACMPNE: mv.visitJumpInsn(IF_ACMPNE, label(in.target)); break;
            case Op.GOTO: case Op.GOTO_W: mv.visitJumpInsn(GOTO, label(in.target)); break;

            case Op.TABLESWITCH: {
                int n = in.switchTargets.length;
                Label dflt = label(in.defaultTarget);
                Label[] ls = new Label[n];
                for (int k = 0; k < n; k++) ls[k] = label(in.switchTargets[k]);
                mv.visitTableSwitchInsn(in.a, in.a + n - 1, dflt, ls);
                break;
            }
            case Op.LOOKUPSWITCH: case Op.LOOKUPSWITCH_SHORT: {
                Label dflt = label(in.defaultTarget);
                Label[] ls = new Label[in.switchTargets.length];
                for (int k = 0; k < ls.length; k++) ls[k] = label(in.switchTargets[k]);
                mv.visitLookupSwitchInsn(dflt, in.switchKeys, ls);
                break;
            }

            // ---- arrays ----
            case Op.NEWARRAY: mv.visitIntInsn(NEWARRAY, jvmArrayType(in.a)); break;
            case Op.NEWARRAY_OBJECT: case Op.NEWARRAY_OBJECT_LIB:
                mv.visitTypeInsn(ANEWARRAY, in.classRef.internalName());
                break;
            case Op.MULTIANEWARRAY: {
                String desc = "[".repeat(Math.max(1, in.b)) + TypeFlow.erase(TypeFlow.primDesc(in.c));
                mv.visitMultiANewArrayInsn(desc, in.a);
                break;
            }
            case Op.MULTIANEWARRAY_OBJECT: case Op.MULTIANEWARRAY_OBJECT_LIB: {
                String desc = "[".repeat(Math.max(1, in.b)) + "L" + in.classRef.internalName() + ";";
                mv.visitMultiANewArrayInsn(desc, in.a);
                break;
            }
            case Op.ARRAYLENGTH: mv.visitInsn(ARRAYLENGTH); break;
            case Op.BALOAD: mv.visitInsn(BALOAD); break;
            case Op.SALOAD: mv.visitInsn(SALOAD); break;
            case Op.CALOAD: mv.visitInsn(CALOAD); break;
            case Op.IALOAD: mv.visitInsn(integralArrayOp(arrayDescBefore(i, 1), false)); break;
            case Op.AALOAD: mv.visitInsn(AALOAD); break;
            case Op.LALOAD: mv.visitInsn(LALOAD); break;
            case Op.BASTORE: mv.visitInsn(BASTORE); break;
            case Op.CASTORE: mv.visitInsn(CASTORE); break;
            case Op.SASTORE: mv.visitInsn(SASTORE); break;
            case Op.IASTORE: mv.visitInsn(integralArrayOp(arrayDescBefore(i, 2), true)); break;
            case Op.AASTORE: mv.visitInsn(AASTORE); break;
            case Op.LASTORE: mv.visitInsn(LASTORE); break;

            // ---- objects ----
            case Op.NEW: case Op.NEW_LIB: mv.visitTypeInsn(NEW, in.classRef.internalName()); break;
            case Op.INSTANCEOF: case Op.INSTANCEOF_LIB:
                mv.visitTypeInsn(INSTANCEOF, in.classRef.internalName());
                break;
            case Op.INSTANCEOF_ARRAYOBJECT: case Op.INSTANCEOF_ARRAYOBJECT_LIB:
                mv.visitTypeInsn(INSTANCEOF, "[".repeat(Math.max(1, in.a)) + "L" + in.classRef.internalName() + ";");
                break;
            case Op.INSTANCEOF_ARRAY:
                mv.visitTypeInsn(INSTANCEOF, "[" + TypeFlow.erase(TypeFlow.primDesc(in.a)));
                break;
            case Op.CHECKCAST: case Op.CHECKCAST_LIB:
                mv.visitTypeInsn(CHECKCAST, in.classRef.internalName());
                break;
            case Op.CHECKCAST_ARRAYOBJECT: case Op.CHECKCAST_ARRAYOBJECT_LIB:
                mv.visitTypeInsn(CHECKCAST, "[".repeat(Math.max(1, in.a)) + "L" + in.classRef.internalName() + ";");
                break;
            case Op.CHECKCAST_ARRAY:
                mv.visitTypeInsn(CHECKCAST, "[" + TypeFlow.erase(TypeFlow.primDesc(in.a)));
                break;
            case Op.CHECKCASTBRANCH: case Op.CHECKCASTBRANCH_LIB: {
                Label ok = new Label();
                mv.visitInsn(DUP);
                mv.visitTypeInsn(INSTANCEOF, in.classRef.internalName());
                mv.visitJumpInsn(IFNE, ok);
                mv.visitInsn(POP);
                mv.visitJumpInsn(GOTO, label(in.target));
                mv.visitLabel(ok);
                mv.visitTypeInsn(CHECKCAST, in.classRef.internalName());
                break;
            }
            case Op.CHECKCASTBRANCH_ARRAY: {
                String desc = "[" + TypeFlow.erase(TypeFlow.primDesc(in.a));
                Label ok = new Label();
                mv.visitInsn(DUP);
                mv.visitTypeInsn(INSTANCEOF, desc);
                mv.visitJumpInsn(IFNE, ok);
                mv.visitInsn(POP);
                mv.visitJumpInsn(GOTO, label(in.target));
                mv.visitLabel(ok);
                mv.visitTypeInsn(CHECKCAST, desc);
                break;
            }
            case Op.ATHROW: mv.visitInsn(ATHROW); break;
            case Op.MONITORENTER: mv.visitInsn(MONITORENTER); break;
            case Op.MONITOREXIT: mv.visitInsn(MONITOREXIT); break;

            // ---- stack ----
            case Op.POP: mv.visitInsn(POP); break;
            case Op.POP2: mv.visitInsn(POP2); break;
            case Op.DUP: mv.visitInsn(DUP); break;
            case Op.DUP2: mv.visitInsn(DUP2); break;
            case Op.DUP_X1: mv.visitInsn(DUP_X1); break;
            case Op.DUP_X2: mv.visitInsn(DUP_X2); break;
            case Op.DUP2_X1: mv.visitInsn(DUP2_X1); break;
            case Op.DUP2_X2: mv.visitInsn(DUP2_X2); break;
            case Op.SWAP: mv.visitInsn(SWAP); break;

            case Op.STRINGLENGTH:
                mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/String", "length", "()I", false);
                break;
            case Op.STRINGALOAD:
                // stack: [string, index]
                mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/String", "charAt", "(I)C", false);
                break;

            case Op.HALT: case Op.THREADDEATH:
                mv.visitMethodInsn(INVOKESTATIC, Emitter.RT, "halt", "()Ljava/lang/Error;", false);
                mv.visitInsn(ATHROW);
                break;

            // ---- invokes ----
            case Op.INVOKEVIRTUAL: case Op.INVOKEVIRTUAL_SHORT: emitInvokeVirtual(i, in); break;
            case Op.INVOKEINTERFACE: emitInvokeInterface(in); break;
            case Op.INVOKESPECIAL: case Op.INVOKENONVIRTUAL:
            case Op.INVOKESPECIAL_LIB: case Op.INVOKENONVIRTUAL_LIB:
                emitInvokeSpecial(in);
                break;
            case Op.INVOKESTATIC: case Op.INVOKESTATIC_LIB: emitInvokeStatic(in); break;
            case Op.JUMPSPECIAL: case Op.JUMPSPECIAL_LIB: emitJumpSpecial(in); break;

            default:
                if (in.op >= Op.ILOAD_0 && in.op < Op.ILOAD_0 + 8) { mv.visitVarInsn(ILOAD, in.op - Op.ILOAD_0); break; }
                if (in.op >= Op.ALOAD_0 && in.op < Op.ALOAD_0 + 8) { mv.visitVarInsn(ALOAD, in.op - Op.ALOAD_0); break; }
                if (in.op >= Op.ISTORE_0 && in.op < Op.ISTORE_0 + 8) { mv.visitVarInsn(ISTORE, in.op - Op.ISTORE_0); break; }
                if (in.op >= Op.ASTORE_0 && in.op < Op.ASTORE_0 + 8) { mv.visitVarInsn(ASTORE, in.op - Op.ASTORE_0); break; }
                throw new IllegalStateException("emitter: unhandled op " + in.op + " (" + Op.NAMES[in.op] + ")");
        }
    }

    // ---------------- helpers ----------------

    private void pushInt(int v) {
        if (v >= -1 && v <= 5) mv.visitInsn(ICONST_0 + v);
        else if (v >= Byte.MIN_VALUE && v <= Byte.MAX_VALUE) mv.visitIntInsn(BIPUSH, v);
        else if (v >= Short.MIN_VALUE && v <= Short.MAX_VALUE) mv.visitIntInsn(SIPUSH, v);
        else mv.visitLdcInsn(v);
    }

    private void rt2(String name, String desc) {
        mv.visitMethodInsn(INVOKESTATIC, Emitter.RT, name, desc, false);
    }

    private String myReturnDesc() {
        return myDesc.substring(myDesc.lastIndexOf(')') + 1);
    }

    private void emitIReturn() {
        String rd = myReturnDesc();
        if (rd.equals("F")) {
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "intBitsToFloat", "(I)F", false);
            mv.visitInsn(FRETURN);
        } else {
            mv.visitInsn(IRETURN);
        }
    }

    private void emitLReturn() {
        String rd = myReturnDesc();
        if (rd.equals("D")) {
            mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "longBitsToDouble", "(J)D", false);
            mv.visitInsn(DRETURN);
        } else {
            mv.visitInsn(LRETURN);
        }
    }

    private void emitThisFieldLoad(int i, Insn in) {
        mv.visitVarInsn(ALOAD, 0);
        if (in.member != null) {
            libGetField(in.member);
        } else {
            ClassInfo.FieldSlot fs = flow.fieldTargets[i];
            mv.visitFieldInsn(GETFIELD, fs.owner.internalName(), fs.field.name, TypeFlow.erase(fs.desc));
        }
    }

    private void emitGetField(int i, Insn in, boolean unused) {
        if (in.member != null) {
            libGetField(in.member);
            return;
        }
        ClassInfo.FieldSlot fs = in.fieldSlot != null ? in.fieldSlot : flow.fieldTargets[i];
        mv.visitFieldInsn(GETFIELD, fs.owner.internalName(), fs.field.name, TypeFlow.erase(fs.desc));
    }

    private void libGetField(CodModule.MemberRef ref) {
        ClassInfo owner = w.resolve(m, ref.classRef);
        String desc = w.memberFieldDesc(m, ref);
        String useDesc = owner.isApp ? TypeFlow.erase(desc) : desc;
        mv.visitFieldInsn(GETFIELD, owner.internalName(), ref.name, useDesc);
        convertAfterLoad(owner, desc);
    }

    private void convertAfterLoad(ClassInfo owner, String realDesc) {
        if (owner.isApp) return;
        if (realDesc.equals("F")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "floatToRawIntBits", "(F)I", false);
        if (realDesc.equals("D")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "doubleToRawLongBits", "(D)J", false);
    }

    private void convertBeforeStore(ClassInfo owner, String realDesc) {
        if (owner.isApp) return;
        if (realDesc.equals("F")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "intBitsToFloat", "(I)F", false);
        if (realDesc.equals("D")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "longBitsToDouble", "(J)D", false);
    }

    private void emitPutField(int i, Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String desc = w.memberFieldDesc(m, in.member);
            convertBeforeStore(owner, desc);
            mv.visitFieldInsn(PUTFIELD, owner.internalName(), in.member.name, owner.isApp ? TypeFlow.erase(desc) : desc);
            return;
        }
        ClassInfo.FieldSlot fs = in.fieldSlot != null ? in.fieldSlot : flow.fieldTargets[i];
        mv.visitFieldInsn(PUTFIELD, fs.owner.internalName(), fs.field.name, TypeFlow.erase(fs.desc));
    }

    private void emitGetStatic(Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String desc = w.memberFieldDesc(m, in.member);
            mv.visitFieldInsn(GETSTATIC, owner.internalName(), in.member.name, owner.isApp ? TypeFlow.erase(desc) : desc);
            convertAfterLoad(owner, desc);
        } else {
            ClassInfo owner = in.staticFieldOwner;
            String desc = TypeFlow.erase(w.typeDescriptor(owner.module, in.staticField.type));
            mv.visitFieldInsn(GETSTATIC, owner.internalName(), in.staticField.name, desc);
        }
    }

    private void emitPutStatic(Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String desc = w.memberFieldDesc(m, in.member);
            convertBeforeStore(owner, desc);
            mv.visitFieldInsn(PUTSTATIC, owner.internalName(), in.member.name, owner.isApp ? TypeFlow.erase(desc) : desc);
        } else {
            ClassInfo owner = in.staticFieldOwner;
            String desc = TypeFlow.erase(w.typeDescriptor(owner.module, in.staticField.type));
            mv.visitFieldInsn(PUTSTATIC, owner.internalName(), in.staticField.name, desc);
        }
    }

    /** Spill/reload arguments around a call whose real signature contains float/double. */
    private void adaptArgsAndCall(int opcode, String owner, String name, String realDesc, boolean iface) {
        List<String> params = TypeFlow.paramDescs(realDesc);
        boolean needs = false;
        for (String p : params) if (p.equals("F") || p.equals("D")) needs = true;
        if (needs) {
            int[] slots = new int[params.size()];
            int s = scratch;
            for (int k = params.size() - 1; k >= 0; k--) {
                String p = params.get(k);
                slots[k] = s;
                if (p.equals("D") || p.equals("J")) {
                    mv.visitVarInsn(LSTORE, s);
                    s += 2;
                } else if (p.charAt(0) == 'L' || p.charAt(0) == '[') {
                    mv.visitVarInsn(ASTORE, s);
                    s += 1;
                } else {
                    mv.visitVarInsn(ISTORE, s);
                    s += 1;
                }
            }
            for (int k = 0; k < params.size(); k++) {
                String p = params.get(k);
                if (p.equals("D")) {
                    mv.visitVarInsn(LLOAD, slots[k]);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "longBitsToDouble", "(J)D", false);
                } else if (p.equals("J")) {
                    mv.visitVarInsn(LLOAD, slots[k]);
                } else if (p.equals("F")) {
                    mv.visitVarInsn(ILOAD, slots[k]);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "intBitsToFloat", "(I)F", false);
                } else if (p.charAt(0) == 'L' || p.charAt(0) == '[') {
                    mv.visitVarInsn(ALOAD, slots[k]);
                } else {
                    mv.visitVarInsn(ILOAD, slots[k]);
                }
            }
        }
        mv.visitMethodInsn(opcode, owner, name, realDesc, iface);
        String ret = TypeFlow.retOf(realDesc);
        if (ret.equals("F")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "floatToRawIntBits", "(F)I", false);
        if (ret.equals("D")) mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "doubleToRawLongBits", "(D)J", false);
    }

    private void emitInvokeVirtual(int i, Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String real = w.memberDesc(m, in.member, false);
            if (owner.isApp) {
                mv.visitMethodInsn(INVOKEVIRTUAL, owner.internalName(), in.member.name, appDescForVirtual(owner, in.member.name, real), false);
            } else {
                // RIM dispatches by vtable slot, so the named owner may be a subclass of
                // the receiver's verifier type (e.g. IOException.getMessage on a caught
                // Throwable). Hoist to the loadable class that introduces the method.
                ClassInfo hoisted = hoistIntroducer(owner, in.member.name, real);
                adaptArgsAndCall(INVOKEVIRTUAL, hoisted.internalName(), in.member.name, real, false);
            }
            return;
        }
        ClassInfo.VSlot slot = flow.virtualTargets[i];
        ClassInfo recv = flow.receiverClasses[i];
        if (slot == null || recv == null) throw new IllegalStateException("unresolved invokevirtual at pc " + in.pc);
        String owner = recv.internalName();
        if (slot.libBacked || !slot.declaring.isApp) {
            adaptArgsAndCall(INVOKEVIRTUAL, owner, slot.name, slot.desc, false);
        } else {
            mv.visitMethodInsn(INVOKEVIRTUAL, owner, slot.name, TypeFlow.eraseMethod(slot.desc), false);
        }
    }

    /** Walk up to the highest runtime-loadable lib class still declaring name+params. */
    private ClassInfo hoistIntroducer(ClassInfo owner, String name, String desc) {
        String key = name + desc.substring(0, desc.lastIndexOf(')') + 1);
        ClassInfo best = owner;
        for (ClassInfo c = owner.superClass(); c != null && !c.isApp; c = c.superClass()) {
            boolean declares = false;
            for (ClassInfo.VSlot v : c.vtable()) {
                if (v.key().equals(key)) { declares = true; break; }
            }
            if (!declares) break;
            if (loadable(c)) best = c;
        }
        return best;
    }

    private static boolean loadable(ClassInfo c) {
        try {
            Class.forName(c.fqn(), false, BodyGen.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** For a member-ref virtual call on an app class, pick erased vs lib-backed desc. */
    private String appDescForVirtual(ClassInfo owner, String name, String realDesc) {
        String key = name + realDesc.substring(0, realDesc.lastIndexOf(')') + 1);
        for (ClassInfo.VSlot v : owner.vtable()) {
            if (v.key().equals(key)) {
                return v.libBacked ? v.desc : TypeFlow.eraseMethod(v.desc);
            }
        }
        ClassInfo.VSlot iv = owner.findLibInterfaceMethod(key);
        if (iv != null) return iv.desc;
        return TypeFlow.eraseMethod(realDesc);
    }

    private void emitInvokeInterface(Insn in) {
        CodModule.InterfaceRef ir = in.iface;
        ClassInfo itf = w.resolve(m, ir.moduleOrdinal, ir.classOrdinal);
        // the type lists live in THIS module's data section; resolve them here
        String real = w.methodDescriptor(m, m.typeList(ir.protoTypeListOff),
                m.firstType(ir.returnTypeListOff), true);
        if (itf.isApp) {
            mv.visitMethodInsn(INVOKEINTERFACE, itf.internalName(), ir.name, TypeFlow.eraseMethod(real), true);
        } else {
            adaptArgsAndCall(INVOKEINTERFACE, itf.internalName(), ir.name, real, true);
        }
    }

    private boolean inSuperChain(ClassInfo target) {
        for (ClassInfo c = ci; c != null; c = c.superClass()) {
            if (c == target) return true;
        }
        return false;
    }

    /**
     * INVOKESPECIAL is only legal for constructors and for a real super call.
     * Same-class nonvirtual calls used to be invokespecial too, which the JVM
     * accepts, but dalvik-dx lowers that to invoke-direct and ART rejects it
     * unless the target is private, static, or {@code <init>}. App methods are
     * public, so those calls are invokevirtual. Their names are not overridden,
     * so the callee is the same method.
     * Everything else (e.g. invokenonvirtual on final methods like
     * Object.getClass) also demotes to INVOKEVIRTUAL — same dispatch result.
     */
    private boolean shouldUseSpecial(ClassInfo owner, String name, String desc) {
        if (name.equals("<init>")) return true;
        if (owner == ci) return false;
        if (!inSuperChain(owner)) return false;
        // a super-call: only when the current class overrides the method,
        // otherwise virtual dispatch reaches the same implementation safely
        String key = name + desc.substring(0, desc.lastIndexOf(')') + 1);
        for (ClassInfo.VSlot v : ci.vtable()) {
            if (v.key().equals(key) && v.declaring == ci) return true;
        }
        return false;
    }

    private void emitInvokeSpecial(Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String real = w.memberDesc(m, in.member, false);
            boolean special = in.member.name.equals("<init>") || shouldUseSpecial(owner, in.member.name, real);
            int opc = special ? INVOKESPECIAL : INVOKEVIRTUAL;
            if (owner.isApp) {
                String d = in.member.name.equals("<init>") ? TypeFlow.eraseMethod(real)
                        : appDescForVirtual(owner, in.member.name, real);
                mv.visitMethodInsn(opc, owner.internalName(), in.member.name, d, false);
            } else {
                ClassInfo target = special ? owner : hoistIntroducer(owner, in.member.name, real);
                adaptArgsAndCall(opc, target.internalName(), in.member.name, real, false);
            }
            return;
        }
        CodModule.Routine target = in.routine;
        ClassInfo owner = w.byFqn(target.owner.fqn());
        String real = w.methodDescriptor(owner.module, target.protoTypes, target.returnType, true);
        boolean special = target.name.equals("<init>") || shouldUseSpecial(owner, target.name, real);
        // private/nonvirtual methods of other classes become public; call virtually
        String desc = descForLocalTarget(owner, target, real);
        mv.visitMethodInsn(special ? INVOKESPECIAL : INVOKEVIRTUAL, owner.internalName(), target.name, desc, false);
    }

    private String descForLocalTarget(ClassInfo owner, CodModule.Routine target, String real) {
        if (target.kind == CodModule.Routine.Kind.VIRTUAL) {
            return appDescForVirtual(owner, target.name, real);
        }
        return TypeFlow.eraseMethod(real);
    }

    private void emitInvokeStatic(Insn in) {
        if (in.member != null) {
            ClassInfo owner = w.resolve(m, in.member.classRef);
            String real = w.memberDesc(m, in.member, true);
            if (owner.isApp) {
                mv.visitMethodInsn(INVOKESTATIC, owner.internalName(), in.member.name, TypeFlow.eraseMethod(real), false);
            } else {
                adaptArgsAndCall(INVOKESTATIC, owner.internalName(), in.member.name, real, false);
            }
            return;
        }
        CodModule.Routine target = in.routine;
        ClassInfo owner = in.routineOwner != null ? in.routineOwner : w.byFqn(target.owner.fqn());
        // resolve owner to the class that actually declares the routine
        owner = w.byFqn(target.owner.fqn());
        String real = w.methodDescriptor(owner.module, target.protoTypes, target.returnType, false);
        mv.visitMethodInsn(INVOKESTATIC, owner.internalName(), target.name, TypeFlow.eraseMethod(real), false);
    }

    private void emitJumpSpecial(Insn in) {
        // tail call: load own parameters, invoke, return result
        String real;
        String name;
        String ownerName;
        boolean ownerIsApp;
        boolean isStaticTarget;
        ClassInfo owner;
        if (in.member != null) {
            owner = w.resolve(m, in.member.classRef);
            real = w.memberDesc(m, in.member, false);
            name = in.member.name;
            ownerName = owner.internalName();
            ownerIsApp = owner.isApp;
            isStaticTarget = false;
        } else {
            CodModule.Routine target = in.routine;
            owner = w.byFqn(target.owner.fqn());
            isStaticTarget = target.isStatic();
            real = w.methodDescriptor(owner.module, target.protoTypes, target.returnType, !isStaticTarget);
            name = target.name;
            ownerName = owner.internalName();
            ownerIsApp = owner.isApp;
        }
        String callDesc = ownerIsApp ? TypeFlow.eraseMethod(real) : real;
        int slot = 0;
        if (!isStaticTarget) {
            mv.visitVarInsn(ALOAD, 0);
            slot = 1;
        }
        for (String p : TypeFlow.paramDescs(callDesc)) {
            switch (p.charAt(0)) {
                case 'J', 'D' -> { mv.visitVarInsn(LLOAD, slot); slot += 2; }
                case 'L', '[' -> { mv.visitVarInsn(ALOAD, slot); slot += 1; }
                case 'F' -> { mv.visitVarInsn(FLOAD, slot); slot += 1; }
                default -> { mv.visitVarInsn(ILOAD, slot); slot += 1; }
            }
        }
        boolean special = name.equals("<init>") || (owner != ci && inSuperChain(owner));
        mv.visitMethodInsn(special ? INVOKESPECIAL : INVOKEVIRTUAL, ownerName, name, callDesc, false);
        String ret = TypeFlow.retOf(callDesc);
        switch (ret.charAt(0)) {
            case 'V' -> mv.visitInsn(RETURN);
            case 'J', 'D' -> mv.visitInsn(ret.equals("D") ? DRETURN : LRETURN);
            case 'L', '[' -> mv.visitInsn(ARETURN);
            case 'F' -> mv.visitInsn(FRETURN);
            default -> mv.visitInsn(IRETURN);
        }
    }

    /**
     * COD uses the int array opcodes for boolean, byte, char, and short arrays
     * because those elements are 32-bit on the COD stack. The JVM requires the
     * matching load/store opcode or verification fails.
     */
    private String arrayDescBefore(int insnIndex, int depthFromTop) {
        TypeFlow.State st = flow.before[insnIndex];
        if (st == null || st.stackSize() <= depthFromTop) return null;
        TypeFlow.Val v = st.peek(depthFromTop);
        return v == null ? null : v.desc;
    }

    private static int integralArrayOp(String desc, boolean store) {
        if (desc == null || desc.length() < 2 || desc.charAt(0) != '[') {
            return store ? IASTORE : IALOAD;
        }
        return switch (desc.charAt(1)) {
            case 'Z', 'B' -> store ? BASTORE : BALOAD;
            case 'C' -> store ? CASTORE : CALOAD;
            case 'S' -> store ? SASTORE : SALOAD;
            default -> store ? IASTORE : IALOAD;
        };
    }

    private static int jvmArrayType(int kind) {
        return switch (kind) {
            case 1 -> T_BOOLEAN;
            case 2 -> T_BYTE;
            case 3 -> T_CHAR;
            case 4 -> T_SHORT;
            case 5, 11 -> T_INT;     // float arrays erased to int[]
            case 6, 12 -> T_LONG;    // double arrays erased to long[]
            default -> throw new IllegalStateException("newarray kind " + kind);
        };
    }
}
