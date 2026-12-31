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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Translates one app ClassInfo into a JVM class file. */
public final class Emitter implements Opcodes {

    static final String RT = "dev/codloader/runtime/Rt";

    private final World w;
    private final ClassInfo ci;
    private final CodModule m;

    public Emitter(World w, ClassInfo ci) {
        this.w = w;
        this.ci = ci;
        this.m = ci.module;
    }

    public byte[] emit() {
        ClassWriter cw = new WorldClassWriter(w);
        CodModule.ClassDef def = ci.def;
        int acc = ACC_PUBLIC | ACC_SUPER;
        if ((def.attributes & 0x10) != 0) acc |= ACC_ABSTRACT;
        if (def.isInterface()) acc = ACC_PUBLIC | ACC_ABSTRACT | ACC_INTERFACE;
        ClassInfo sup = ci.superClass();
        String supName = sup != null ? sup.internalName() : "java/lang/Object";
        if (def.isInterface()) supName = "java/lang/Object";
        List<String> itfs = new ArrayList<>();
        for (ClassInfo itf : ci.interfaces()) itfs.add(itf.internalName());
        cw.visit(V1_8, acc, ci.internalName(), null, supName, itfs.toArray(new String[0]));

        for (ClassInfo.FieldSlot fs : ci.ownInstanceSlots()) {
            cw.visitField(ACC_PUBLIC, fs.field.name, TypeFlow.erase(fs.desc), null, null).visitEnd();
        }
        for (CodModule.FieldDef f : def.staticFields) {
            int facc = ACC_PUBLIC | ACC_STATIC;
            // JVM interface fields must be public, static, and final.
            if (def.isInterface()) facc |= ACC_FINAL;
            cw.visitField(facc, f.name, TypeFlow.erase(w.typeDescriptor(m, f.type)), null, null).visitEnd();
        }

        boolean sawClinit = false;
        for (List<CodModule.Routine> list : List.of(def.virtualRoutines, def.nonvirtualRoutines, def.staticRoutines)) {
            for (CodModule.Routine r : list) {
                if (r == null) continue;
                if (r.isClinit()) sawClinit = true;
                try {
                    emitMethod(cw, r);
                } catch (RuntimeException e) {
                    throw new IllegalStateException("emitting " + ci.fqn() + "." + r.name + ": " + e, e);
                }
            }
        }
        if (!sawClinit && hasStaticInitData()) {
            MethodVisitor mv = cw.visitMethod(ACC_STATIC, "<clinit>", "()V", null, null);
            mv.visitCode();
            emitStaticInit(mv);
            mv.visitInsn(RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        cw.visitEnd();
        return cw.toByteArray();
    }

    private boolean hasStaticInitData() {
        for (CodModule.FieldDef f : ci.def.staticFields) {
            if (m.initStatics.containsKey(f.address) || m.initStaticStrings.containsKey(f.address)) return true;
        }
        return false;
    }

    private void emitStaticInit(MethodVisitor mv) {
        for (CodModule.FieldDef f : ci.def.staticFields) {
            String desc = TypeFlow.erase(w.typeDescriptor(m, f.type));
            String str = m.initStaticStrings.get(f.address);
            Integer lo = m.initStatics.get(f.address);
            if (str != null) {
                mv.visitLdcInsn(str);
                mv.visitFieldInsn(PUTSTATIC, ci.internalName(), f.name, desc);
            } else if (lo != null) {
                if (desc.equals("J")) {
                    Integer hi = m.initStatics.getOrDefault(f.address + 1, 0);
                    long v = (lo & 0xFFFFFFFFL) | ((long) hi << 32);
                    mv.visitLdcInsn(v);
                } else {
                    mv.visitLdcInsn(lo.intValue());
                }
                mv.visitFieldInsn(PUTSTATIC, ci.internalName(), f.name, desc);
            }
        }
    }

    // ---------------- method emission ----------------

    /** Returns {name, desc, access, libBacked} resolution for a routine. */
    private String[] methodSig(CodModule.Routine r) {
        boolean isStatic = r.isClinit() || r.isStatic();
        String real = w.methodDescriptor(m, r.protoTypes, r.returnType, !isStatic);
        String name = r.name;
        if (r.isClinit()) { name = "<clinit>"; real = "()V"; }
        boolean libBacked = false;
        if (r.kind == CodModule.Routine.Kind.VIRTUAL) {
            ClassInfo.VSlot slot = ci.slotOf(r);
            if (slot != null && slot.libBacked) libBacked = true;
            if (!libBacked) {
                String key = name + real.substring(0, real.lastIndexOf(')') + 1);
                ClassInfo.VSlot iv = ci.findLibInterfaceMethod(key);
                if (iv != null) libBacked = true;
            }
        }
        String desc = libBacked ? real : TypeFlow.eraseMethod(real);
        return new String[]{name, desc, libBacked ? "1" : "0"};
    }

    private void emitMethod(ClassWriter cw, CodModule.Routine r) {
        String[] sig = methodSig(r);
        String name = sig[0], desc = sig[1];
        boolean isStatic = r.isClinit() || r.isStatic();
        int acc = ACC_PUBLIC;
        if (isStatic && !name.equals("<init>")) acc |= ACC_STATIC;
        if (name.equals("<clinit>")) acc = ACC_STATIC;
        // Interface instance methods are abstract. <clinit> is a real static
        // initializer and must keep its body, or constant interfaces never run.
        if (ci.def.isInterface() && !name.equals("<clinit>")) {
            cw.visitMethod(acc | ACC_ABSTRACT, name, desc, null, null).visitEnd();
            return;
        }

        MethodVisitor mv = cw.visitMethod(acc, name, desc, null, null);
        mv.visitCode();
        if (name.equals("<clinit>")) emitStaticInit(mv);
        if (sig[2].equals("1")) {
            // a method that keeps a library signature receives real floats/doubles;
            // the body works on raw bits in the same local slots
            int local = isStatic ? 0 : 1;
            for (String p : TypeFlow.paramDescs(desc)) {
                if (p.equals("F")) {
                    mv.visitVarInsn(FLOAD, local);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Float", "floatToRawIntBits", "(F)I", false);
                    mv.visitVarInsn(ISTORE, local);
                } else if (p.equals("D")) {
                    mv.visitVarInsn(DLOAD, local);
                    mv.visitMethodInsn(INVOKESTATIC, "java/lang/Double", "doubleToRawLongBits", "(D)J", false);
                    mv.visitVarInsn(LSTORE, local);
                }
                local += p.equals("J") || p.equals("D") ? 2 : 1;
            }
        }

        List<Insn> insns = new Decoder(w, m, r).decode();
        TypeFlow flow = new TypeFlow(w, m, ci, r, insns);
        flow.run();
        new BodyGen(w, ci, m, r, insns, flow, mv, desc, name).run();

        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    /** ClassWriter that resolves common superclasses through the COD world. */
    static final class WorldClassWriter extends ClassWriter {
        private final World w;
        WorldClassWriter(World w) {
            super(COMPUTE_FRAMES);
            this.w = w;
        }
        @Override protected String getCommonSuperClass(String a, String b) {
            ClassInfo ca = byInternal(a), cb = byInternal(b);
            if (ca != null && cb != null) {
                for (ClassInfo x = ca; x != null; x = x.superClass()) {
                    for (ClassInfo y = cb; y != null; y = y.superClass()) {
                        if (x == y) return loadable(x);
                    }
                }
            }
            return "java/lang/Object";
        }
        private ClassInfo byInternal(String name) {
            try {
                return w.forceByFqn(name.replace('/', '.'));
            } catch (Exception e) {
                return null;
            }
        }
        /** Climb to the nearest class that will actually exist at runtime (shim or app). */
        private String loadable(ClassInfo c) {
            for (ClassInfo x = c; x != null; x = x.superClass()) {
                if (x.isApp) return x.internalName();
                try {
                    Class.forName(x.fqn(), false, Emitter.class.getClassLoader());
                    return x.internalName();
                } catch (ClassNotFoundException e) {
                    // climb
                }
            }
            return "java/lang/Object";
        }
    }
}
