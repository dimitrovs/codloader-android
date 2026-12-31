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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Unified class model for both app (translated) and library (shimmed) classes. */
public final class ClassInfo {

    public final World world;
    public final CodModule module;
    public final CodModule.ClassDef def;
    public final boolean isApp;

    private ClassInfo superInfo;
    private boolean superResolved;
    private List<VSlot> vtable;
    private List<FieldSlot> instanceSlots;   // local-module portion, cumulative over app super chain
    private Map<Integer, FieldSlot> bySlot;

    /** One virtual-table slot. */
    public static final class VSlot {
        public final String name;
        public final String desc;            // real (un-erased) JVM descriptor
        public final ClassInfo declaring;
        public final CodModule.Routine routine;  // null for inherited entries
        /** true when this slot is declared by, or overrides, a library method —
         *  such methods keep their real (un-erased) JVM signature. */
        public boolean libBacked;

        VSlot(String name, String desc, ClassInfo declaring, CodModule.Routine routine) {
            this.name = name;
            this.desc = desc;
            this.declaring = declaring;
            this.routine = routine;
        }

        String key() {
            // override matching: name + parameter types (no return)
            return name + desc.substring(0, desc.lastIndexOf(')') + 1);
        }
    }

    public static final class FieldSlot {
        public final CodModule.FieldDef field;
        public final ClassInfo owner;
        public final int slot;
        public final String desc;            // real descriptor

        FieldSlot(CodModule.FieldDef field, ClassInfo owner, int slot, String desc) {
            this.field = field;
            this.owner = owner;
            this.slot = slot;
            this.desc = desc;
        }
    }

    ClassInfo(World world, CodModule module, CodModule.ClassDef def, boolean isApp) {
        this.world = world;
        this.module = module;
        this.def = def;
        this.isApp = isApp;
    }

    public String fqn() { return def.fqn(); }
    public String internalName() { return fqn().replace('.', '/'); }
    public boolean isInterface() { return def.isInterface(); }

    public ClassInfo superClass() {
        if (!superResolved) {
            superResolved = true;
            if (def.symbolSuper != null) {
                superInfo = def.symbolSuper.isEmpty() ? null : lookupSymbol(def.symbolSuper);
            } else {
                superInfo = world.resolve(module, def.superModOrd, def.superClsOrd);
            }
        }
        return superInfo;
    }

    public List<ClassInfo> interfaces() {
        if (def.symbolInterfaces != null) {
            List<ClassInfo> out = new ArrayList<>();
            for (String fqn : def.symbolInterfaces) {
                ClassInfo ci = lookupSymbol(fqn);
                if (ci != null) out.add(ci);
            }
            return out;
        }
        List<ClassInfo> out = new ArrayList<>();
        for (int i = 0; i < def.interfacePairs.length; i += 2) {
            ClassInfo ci = world.resolve(module, def.interfacePairs[i], def.interfacePairs[i + 1]);
            if (ci != null) out.add(ci);
        }
        return out;
    }

    /** A symbol-table class names its super and interfaces; they may live in another container. */
    private ClassInfo lookupSymbol(String fqn) {
        ClassInfo ci = world.byFqn(fqn);
        if (ci != null) return ci;
        return world.forceByFqn(fqn);
    }

    public boolean isSubtypeOf(ClassInfo other) {
        for (ClassInfo c = this; c != null; c = c.superClass()) {
            if (c == other) return true;
            for (ClassInfo i : c.interfaces()) {
                if (i.isSubtypeOf(other)) return true;
            }
        }
        return false;
    }

    // ---------------- vtable ----------------

    public List<VSlot> vtable() {
        if (vtable != null) return vtable;
        List<VSlot> vt = new ArrayList<>();
        ClassInfo sup = superClass();
        if (sup != null) vt.addAll(sup.vtable());
        Map<String, Integer> slotByKey = new HashMap<>();
        for (int i = 0; i < vt.size(); i++) slotByKey.put(vt.get(i).key(), i);
        for (CodModule.Routine r : def.virtualRoutines) {
            if (r == null) continue;   // abstract with no stub: cannot extend table safely
            String desc = r.resolvedDesc != null
                    ? r.resolvedDesc
                    : world.methodDescriptor(module, r.protoTypes, r.returnType, true);
            VSlot slot = new VSlot(r.name, desc, this, r);
            slot.libBacked = !isApp;
            Integer existing = slotByKey.get(slot.key());
            if (existing != null) {
                VSlot old = vt.get(existing);
                slot.libBacked = slot.libBacked || old.libBacked || !old.declaring.isApp;
                vt.set(existing, slot);
            } else {
                slotByKey.put(slot.key(), vt.size());
                vt.add(slot);
            }
        }
        vtable = vt;
        return vt;
    }

    /** The vtable slot whose routine is r (for app method emission), or null. */
    public VSlot slotOf(CodModule.Routine r) {
        for (VSlot v : vtable()) {
            if (v.routine == r) return v;
        }
        return null;
    }

    /**
     * Search the library interfaces implemented by this class (and app
     * ancestors) for a method matching name+params — such app methods must
     * keep the interface's real signature.
     */
    public VSlot findLibInterfaceMethod(String key) {
        for (ClassInfo c = this; c != null && c.isApp; c = c.superClass()) {
            for (ClassInfo itf : c.interfaces()) {
                VSlot v = searchInterface(itf, key);
                if (v != null) return v;
            }
        }
        return null;
    }

    private static VSlot searchInterface(ClassInfo itf, String key) {
        if (!itf.isApp) {
            for (VSlot v : itf.vtable()) {
                if (v.key().equals(key)) return v;
            }
        }
        for (ClassInfo parent : itf.interfaces()) {
            VSlot v = searchInterface(parent, key);
            if (v != null) return v;
        }
        return null;
    }

    public VSlot vslot(int index) {
        List<VSlot> vt = vtable();
        if (index < 0 || index >= vt.size()) {
            throw new IllegalStateException("vtable index " + index + " out of range for " + fqn() + " (size " + vt.size() + ")");
        }
        return vt.get(index);
    }

    // ---------------- instance field slots ----------------

    /**
     * Instance field operands address fields by word offset (a long or double
     * takes two), accumulating over the app-local super chain;
     * a library superclass contributes nothing (module-local addressing).
     */
    public int slotBase() {
        ClassInfo sup = superClass();
        if (sup == null || !sup.isApp) return 0;
        sup.instanceSlots();
        return sup.slotEnd();
    }

    private int slotEnd;

    private List<FieldSlot> instanceSlots() {
        if (instanceSlots != null) return instanceSlots;
        List<FieldSlot> out = new ArrayList<>();
        int slot = slotBase();
        for (CodModule.FieldDef f : def.fields) {
            String desc = world.typeDescriptor(module, f.type);
            out.add(new FieldSlot(f, this, slot, desc));
            slot += desc.equals("J") || desc.equals("D") ? 2 : 1;
        }
        slotEnd = slot;
        instanceSlots = out;
        bySlot = new LinkedHashMap<>();
        for (FieldSlot fs : out) bySlot.put(fs.slot, fs);
        return out;
    }

    public List<FieldSlot> ownInstanceSlots() { return instanceSlots(); }

    private int slotEnd() {
        instanceSlots();
        return slotEnd;
    }

    /** Find the field at instance slot n, searching this class then app superclasses. */
    public FieldSlot fieldAtSlot(int n) {
        for (ClassInfo c = this; c != null && c.isApp; c = c.superClass()) {
            c.instanceSlots();
            FieldSlot fs = c.bySlot.get(n);
            if (fs != null) return fs;
        }
        return null;
    }

    /**
     * Fixup-table field references (used when a superclass lives in another
     * module, so the linker has to add its size) name the declaring class and
     * the field's index among that class's own fields, whatever their width.
     */
    public FieldSlot fieldAtIndex(int n) {
        List<FieldSlot> own = instanceSlots();
        return n >= 0 && n < own.size() ? own.get(n) : null;
    }

    /** Look up a virtual/nonvirtual/static routine declared in this class by name+desc. */
    public CodModule.Routine findRoutine(String name, String desc) {
        for (List<CodModule.Routine> list : List.of(def.virtualRoutines, def.nonvirtualRoutines, def.staticRoutines)) {
            for (CodModule.Routine r : list) {
                if (r == null || !r.name.equals(name)) continue;
                String d = r.resolvedDesc != null
                        ? r.resolvedDesc
                        : world.methodDescriptor(module, r.protoTypes, r.returnType, !r.isStatic());
                if (d.equals(desc)) return r;
            }
        }
        return null;
    }
}
