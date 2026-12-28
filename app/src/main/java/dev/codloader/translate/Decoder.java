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
import dev.codloader.cod.CodModule.Patch;
import dev.codloader.cod.CodModule.PatchKind;

import java.util.ArrayList;
import java.util.List;

/** Decodes a routine's bytecode into resolved {@link Insn}s. */
public final class Decoder {

    private final World world;
    private final CodModule m;
    private final CodModule.Routine routine;
    private final byte[] code;
    private final int base;   // code-segment offset of pc 0
    private int pos;          // absolute position in code segment

    public Decoder(World world, CodModule m, CodModule.Routine routine) {
        this.world = world;
        this.m = m;
        this.routine = routine;
        this.code = m.code;
        this.base = routine.codeOffset;
    }

    public List<Insn> decode() {
        List<Insn> out = new ArrayList<>();
        pos = base;
        int end = base + routine.codeLength;
        while (pos < end) {
            int pc = pos - base;
            int op = u1();
            if (op == Op.PREFIX) op = 256 + u1();
            // extended-page constants (found in the 7.1 browser): 285/286 = dconst_0/1,
            // 287..289 = fconst_0/1/2. They become plain raw-bits pushes.
            Insn in;
            if (op == 285 || op == 286) {
                in = new Insn(pc, Op.LIPUSH);
                in.lconst = Double.doubleToRawLongBits(op - 285);
            } else if (op >= 287 && op <= 289) {
                in = new Insn(pc, Op.IIPUSH);
                in.lconst = Float.floatToRawIntBits(op - 287);
            } else {
                in = new Insn(pc, op);
                decodeOperands(in);
            }
            in.len = (pos - base) - pc;
            out.add(in);
        }
        return out;
    }

    private int u1() { return code[pos++] & 0xFF; }
    private int s1() { return code[pos++]; }
    private int u2() { int v = (code[pos] & 0xFF) | ((code[pos + 1] & 0xFF) << 8); pos += 2; return v; }
    private int s2() { return (short) u2(); }
    private int s4() {
        int v = (code[pos] & 0xFF) | ((code[pos+1] & 0xFF) << 8) | ((code[pos+2] & 0xFF) << 16) | ((code[pos+3] & 0xFF) << 24);
        pos += 4; return v;
    }
    private long s8() { long lo = s4() & 0xFFFFFFFFL; long hi = s4(); return lo | (hi << 32); }

    private Patch patchHere() { return m.patches.get(pos); }

    private void decodeOperands(Insn in) {
        switch (in.op) {
            // ---- invokes ----
            case Op.INVOKEVIRTUAL: {
                Patch p = patchHere();
                int v = s2();
                if (p != null && p.kind() == PatchKind.VIRTUAL) {
                    in.member = m.virtualRoutineFixups.get(p.index()).ref;
                } else if (v < -1) {
                    in.member = m.virtualRoutineFixups.get(-(v + 2)).ref;
                } else {
                    in.vtIndex = v;
                }
                in.argCount = u1();
                break;
            }
            case Op.INVOKEVIRTUAL_SHORT: {
                int b = u1();
                in.vtIndex = b >> 2;
                in.argCount = (b & 3) + 1;
                break;
            }
            case Op.INVOKEINTERFACE: {
                int off = u2();
                in.iface = m.interfaceRefsByOffset.get(off);
                if (in.iface == null) throw new IllegalStateException("no interface ref at offset " + off);
                in.argCount = u1();
                u2(); // hash/extra
                break;
            }
            case Op.INVOKENONVIRTUAL: case Op.INVOKESPECIAL: {
                Patch p = patchHere();
                int off = u2();
                if (p != null && p.kind() == PatchKind.ROUTINE) {
                    in.member = m.routineFixups.get(p.index()).ref;
                } else {
                    in.routine = m.routinesByOffset.get(off);
                    if (in.routine == null) throw new IllegalStateException("no local routine at " + off);
                }
                in.argCount = u1();
                break;
            }
            case Op.INVOKENONVIRTUAL_LIB: case Op.INVOKESPECIAL_LIB: {
                Patch p = patchHere();
                int mod = u1();
                int off = u2();
                resolveLibRoutine(in, p, mod, off, m.routineFixups);
                in.argCount = u1();
                break;
            }
            case Op.INVOKESTATIC: {
                int cls = u1();
                int off = u2();
                in.routineOwner = world.resolve(m, 0, cls);
                in.routine = m.routinesByOffset.get(off);
                if (in.routine == null) throw new IllegalStateException("no local routine at " + off);
                break;
            }
            case Op.INVOKESTATIC_LIB: {
                Patch p = patchHere();
                int mod = u1();
                int cls = u1();
                int off = u2();
                if (p != null && p.kind() == PatchKind.STATIC_ROUTINE) {
                    in.member = m.staticRoutineFixups.get(p.index()).ref;
                } else if (mod == 255) {
                    in.member = m.routineFixups.get(off).ref;
                } else {
                    CodModule sib = siblingModule(mod);
                    in.routineOwner = world.resolve(m, mod, cls);
                    in.routine = sib.routinesByOffset.get(off);
                    if (in.routine == null) throw new IllegalStateException("no sibling routine at " + off);
                }
                break;
            }
            case Op.JUMPSPECIAL: {
                Patch p = patchHere();
                int off = u2();
                if (p != null && p.kind() == PatchKind.ROUTINE) {
                    in.member = m.routineFixups.get(p.index()).ref;
                } else {
                    in.routine = m.routinesByOffset.get(off);
                }
                break;
            }
            case Op.JUMPSPECIAL_LIB: {
                Patch p = patchHere();
                int mod = u1();
                int off = u2();
                resolveLibRoutine(in, p, mod, off, m.routineFixups);
                break;
            }
            case Op.IINVOKENATIVE: case Op.INVOKENATIVE: case Op.LINVOKENATIVE: {
                in.argCount = u1();
                in.a = u2();   // native id
                break;
            }

            // ---- frame/sync ----
            case Op.ENTER: case Op.XENTER: case Op.ENTER_NARROW: case Op.SYNCH: case Op.CLINIT_WAIT:
                break;
            case Op.ENTER_WIDE: case Op.XENTER_WIDE:
                in.a = u1(); in.b = u1(); in.c = u1();
                break;
            case Op.SYNCH_STATIC:
                in.classRef = world.resolve(m, 0, u1());
                break;

            // ---- returns ----
            case Op.IRETURN_BIPUSH: in.lconst = s1(); break;
            case Op.IRETURN_SIPUSH: in.lconst = s2(); break;
            case Op.IRETURN_IIPUSH: in.lconst = s4(); break;
            case Op.IRETURN: case Op.ARETURN: case Op.LRETURN: case Op.RETURN:
            case Op.CLINIT_RETURN: case Op.NOENTER_RETURN:
                break;
            case Op.IRETURN_FIELD: case Op.ARETURN_FIELD:
                decodeFieldOperand(in, 0);
                break;
            case Op.IRETURN_FIELD_WIDE: case Op.ARETURN_FIELD_WIDE:
                decodeFieldOperand(in, 256);
                break;

            // ---- constants ----
            case Op.ACONST_NULL: case Op.ICONST_0: case Op.ICONST_1: case Op.LDC_NULLSTR:
                break;
            case Op.BIPUSH: in.lconst = s1(); break;
            case Op.SIPUSH: in.lconst = s2(); break;
            case Op.IIPUSH: in.lconst = s4(); break;
            case Op.LIPUSH: in.lconst = s8(); break;
            case Op.LDC: in.str = m.literal(u2()); break;
            case Op.LDC_UNICODE: { u2(); in.str = m.literal(u2()); break; }
            case Op.ARRAYINIT: {
                in.a = u1();          // element kind
                int len = u2();       // size of the literal's data in bytes, whatever the element size
                int off = u2();
                in.b = len;
                in.blob = m.dataBytes(off, len);
                break;
            }
            case Op.STRINGARRAYINIT: {
                int n = u2();
                in.strs = new String[n];
                for (int i = 0; i < n; i++) in.strs[i] = m.literal(u2());
                break;
            }

            // ---- locals ----
            case Op.ILOAD: case Op.ALOAD: case Op.LLOAD:
            case Op.ISTORE: case Op.ASTORE: case Op.LSTORE:
                in.a = u1();
                break;
            case Op.ILOAD_WIDE: case Op.ALOAD_WIDE: case Op.LLOAD_WIDE:
            case Op.ISTORE_WIDE: case Op.ASTORE_WIDE: case Op.LSTORE_WIDE:
                in.a = u2();
                break;
            case Op.IINC: in.a = u1(); in.lconst = s1(); break;
            case Op.IINC_WIDE: in.a = u2(); in.lconst = s2(); break;

            // ---- instance fields ----
            case Op.PUTFIELD: case Op.LPUTFIELD: case Op.GETFIELD: case Op.LGETFIELD:
            case Op.ALOAD_0_GETFIELD: case Op.PUTFIELD_RETURN:
                decodeFieldOperand(in, 0);
                break;
            case Op.PUTFIELD_WIDE: case Op.LPUTFIELD_WIDE: case Op.GETFIELD_WIDE: case Op.LGETFIELD_WIDE:
            case Op.ALOAD_0_GETFIELD_WIDE: case Op.PUTFIELD_RETURN_WIDE:
                decodeFieldOperand(in, 256);
                break;

            // ---- statics ----
            case Op.PUTSTATIC: case Op.LPUTSTATIC: case Op.GETSTATIC: case Op.LGETSTATIC: {
                int cls = u1();
                int addr = u2();
                resolveLocalStatic(in, m, addr);
                break;
            }
            case Op.PUTSTATIC_LIB: case Op.LPUTSTATIC_LIB: case Op.GETSTATIC_LIB: case Op.LGETSTATIC_LIB: {
                Patch p = patchHere();
                int mod = u1();
                int cls = u1();
                int addr = u2();
                if (p != null && p.kind() == PatchKind.STATIC_FIELD) {
                    in.member = m.staticFieldFixups.get(p.index()).ref;
                } else if (mod == 255) {
                    in.member = m.staticFieldFixups.get(addr).ref;
                } else {
                    CodModule sib = siblingModule(mod);
                    resolveLocalStatic(in, sib, addr);
                }
                break;
            }

            // ---- branches ----
            case Op.IF_ICMPEQ: case Op.IF_ACMPEQ: case Op.IFEQ: case Op.IF_ICMPNE: case Op.IF_ACMPNE:
            case Op.IFNE: case Op.IF_ICMPGT: case Op.IFGT: case Op.IF_ICMPGE: case Op.IFGE:
            case Op.IF_ICMPLT: case Op.IFLT: case Op.IF_ICMPLE: case Op.IFLE: case Op.IFNULL:
            case Op.IFNONNULL: case Op.GOTO: {
                int opPos = pos;
                in.target = (opPos + s1()) - base;
                break;
            }
            case Op.GOTO_W: {
                int opPos = pos;
                in.target = (opPos + s2()) - base;
                break;
            }
            case Op.TABLESWITCH: {
                int n = u2();
                in.a = s4();   // low (value of table[0], the default entry)
                in.switchTargets = new int[n];
                for (int i = 0; i < n; i++) {
                    int opPos = pos;
                    in.switchTargets[i] = (opPos + s2()) - base;
                }
                in.defaultTarget = in.switchTargets[0];
                break;
            }
            case Op.LOOKUPSWITCH_SHORT: case Op.LOOKUPSWITCH: {
                int n = u2();
                in.switchKeys = new int[n];
                in.switchTargets = new int[n];
                for (int i = 0; i < n; i++) {
                    in.switchKeys[i] = (in.op == Op.LOOKUPSWITCH_SHORT) ? s2() : s4();
                    int opPos = pos;
                    in.switchTargets[i] = (opPos + s2()) - base;
                }
                int opPos = pos;
                in.defaultTarget = (opPos + s2()) - base;
                break;
            }

            // ---- arrays ----
            case Op.NEWARRAY: in.a = u1(); break;
            case Op.MULTIANEWARRAY: in.a = u1(); in.b = u1(); in.c = u1(); break;  // dims, nesting, kind (order TBV)
            case Op.ARRAYLENGTH: break;
            case Op.NEWARRAY_OBJECT: decodeClassOperand(in, false); break;
            case Op.NEWARRAY_OBJECT_LIB: decodeClassOperand(in, true); break;
            case Op.MULTIANEWARRAY_OBJECT: decodeClassOperand(in, false); in.a = u1(); in.b = u1(); break;
            case Op.MULTIANEWARRAY_OBJECT_LIB: decodeClassOperand(in, true); in.a = u1(); in.b = u1(); break;
            case Op.BALOAD: case Op.SALOAD: case Op.CALOAD: case Op.IALOAD: case Op.AALOAD: case Op.LALOAD:
            case Op.BASTORE: case Op.CASTORE: case Op.SASTORE: case Op.IASTORE: case Op.AASTORE: case Op.LASTORE:
                break;

            // ---- objects/classes ----
            case Op.NEW: case Op.CLINIT: case Op.INSTANCEOF: case Op.CHECKCAST:
                decodeClassOperand(in, false);
                break;
            case Op.NEW_LIB: case Op.CLINIT_LIB: case Op.INSTANCEOF_LIB: case Op.CHECKCAST_LIB:
                decodeClassOperand(in, true);
                break;
            case Op.INSTANCEOF_ARRAYOBJECT: case Op.CHECKCAST_ARRAYOBJECT:
                decodeClassOperand(in, false);
                in.a = u1();
                break;
            case Op.INSTANCEOF_ARRAYOBJECT_LIB: case Op.CHECKCAST_ARRAYOBJECT_LIB:
                decodeClassOperand(in, true);
                in.a = u1();
                break;
            case Op.INSTANCEOF_ARRAY: case Op.CHECKCAST_ARRAY:
                in.a = u1(); in.b = s1();
                break;
            case Op.CHECKCASTBRANCH: {
                decodeClassOperand(in, false);
                int opPos = pos;
                in.target = (opPos + s2()) - base;
                break;
            }
            case Op.CHECKCASTBRANCH_LIB: {
                decodeClassOperand(in, true);
                int opPos = pos;
                in.target = (opPos + s2()) - base;
                break;
            }
            case Op.CHECKCASTBRANCH_ARRAY: {
                in.a = u1(); in.b = u1();
                int opPos = pos;
                in.target = (opPos + s2()) - base;
                break;
            }
            case Op.ATHROW: case Op.MONITORENTER: case Op.MONITOREXIT:
                break;

            // ---- stack/misc/arith/conversions: no operands ----
            default: {
                if (in.op >= 49 && in.op <= 92) break;       // const-index load/store covered above; *_n forms
                if (in.op >= 113 && in.op <= 119) break;     // conversions
                if (in.op >= 122 && in.op <= 144) break;     // arithmetic
                if (in.op >= 202 && in.op <= 218 && in.op != Op.PREFIX) break; // stack ops, isreal, string ops
                if (in.op >= 256 && in.op <= 281) break;     // ext float/double ops
                if (in.op == 0 || in.op == Op.HALT || in.op == Op.THREADDEATH) break;
                throw new IllegalStateException("undecoded opcode " + in.op + " (" + Op.NAMES[in.op] + ") at pc " + in.pc
                        + " in " + routine.owner.fqn() + "." + routine.name);
            }
        }
    }

    private void resolveLibRoutine(Insn in, Patch p, int mod, int off, List<CodModule.FixupEntry> table) {
        if (p != null && (p.kind() == PatchKind.ROUTINE || p.kind() == PatchKind.STATIC_ROUTINE)) {
            List<CodModule.FixupEntry> t = p.kind() == PatchKind.ROUTINE ? m.routineFixups : m.staticRoutineFixups;
            in.member = t.get(p.index()).ref;
        } else if (mod == 255) {
            in.member = table.get(off).ref;
        } else {
            CodModule sib = siblingModule(mod);
            in.routine = sib.routinesByOffset.get(off);
            if (in.routine == null) throw new IllegalStateException("no sibling routine at " + off + " in mod " + mod);
        }
    }

    private CodModule siblingModule(int modOrd) {
        CodModule.ModuleUse use = m.modules.get(modOrd);
        return world.loadModule(use.name());
    }

    private void resolveLocalStatic(Insn in, CodModule owner, int addr) {
        for (CodModule.ClassDef c : owner.classes) {
            for (CodModule.FieldDef f : c.staticFields) {
                if (f.address == addr) {
                    in.staticField = f;
                    in.staticFieldOwner = world.byFqn(c.fqn());
                    return;
                }
            }
        }
        throw new IllegalStateException("no static field at addr " + addr + " in " + owner.fileName);
    }

    private void decodeFieldOperand(Insn in, int page) {
        Patch p = patchHere();
        int v = m.fieldBytesUnsigned ? u1() : s1();
        if (p != null && p.kind() == PatchKind.FIELD) {
            resolveFieldFixup(in, m.fieldFixups.get(p.index()));
        } else if (v < -1) {
            resolveFieldFixup(in, m.fieldFixups.get(-(v + 2)));
        } else {
            in.a = v + page;   // local instance slot; receiver type resolved later
            in.vtIndex = Integer.MIN_VALUE;
        }
    }

    private void resolveFieldFixup(Insn in, CodModule.FixupEntry e) {
        if (e.ref.typeListOff < 0) {
            // MemberRefLocal: (local class ordinal, slot)
            int slot = -1 - e.ref.typeListOff;
            ClassInfo ci = world.resolve(m, 0, e.ref.classRef.classOrdinal);
            ClassInfo.FieldSlot fs = ci.fieldAtIndex(slot);
            if (fs == null) throw new IllegalStateException("no field index " + slot + " in " + ci.fqn());
            in.fieldSlot = fs;
        } else {
            in.member = e.ref;
        }
    }

    private void decodeClassOperand(Insn in, boolean lib) {
        if (lib) {
            Patch p = patchHere();
            int mod = u1();
            int cls = u1();
            if (p != null && p.kind() == PatchKind.CLASS) {
                in.classRef = world.resolve(m, m.classRefs.get(p.index()));
            } else if (p != null && p.kind() == PatchKind.MODULE) {
                in.classRef = world.resolve(m, p.index(), cls);
            } else {
                in.classRef = world.resolve(m, mod, cls);
            }
        } else {
            in.classRef = world.resolve(m, 0, u1());
        }
    }
}
