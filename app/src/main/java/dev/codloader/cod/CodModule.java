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

package dev.codloader.cod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parsed representation of one raw COD module (one DE C0 FF FF image).
 * Offsets: code offsets are relative to the code segment; data offsets are
 * relative to the data segment.
 *
 * Format reference: refs/COD_FORMAT.md and refs/OPCODES.md.
 */
public final class CodModule {

    // ---- header ----
    public String fileName;          // e.g. net_rim_device_apps_games_brickbreaker-1.cod
    public int fileVersion;          // >= 76 -> alias/sibling format
    public int flags;
    public byte[] code;              // code segment
    public byte[] data;              // data segment
    public boolean aliasFormat;

    // ---- data section ----
    public int dsFlags, dsVersion;
    public int numModules;
    public int staticSize;
    public boolean fieldBytesUnsigned;   // dsFlags & 0x10 (IsBrittle)

    public final List<ModuleUse> modules = new ArrayList<>();
    public final List<ClassDef> classes = new ArrayList<>();
    public final List<ClassRef> classRefs = new ArrayList<>();
    public int classRefsOff;

    public final List<FixupEntry> routineFixups = new ArrayList<>();
    public final List<FixupEntry> staticRoutineFixups = new ArrayList<>();
    public final List<FixupEntry> virtualRoutineFixups = new ArrayList<>();
    /** fieldsFixups followed by localFieldsFixups — shared "fixedFields" index space. */
    public final List<FixupEntry> fieldFixups = new ArrayList<>();
    public final List<FixupEntry> staticFieldFixups = new ArrayList<>();
    public final List<InterfaceRef> interfaceRefs = new ArrayList<>();
    public final Map<Integer, InterfaceRef> interfaceRefsByOffset = new HashMap<>();

    /** code offset of an operand -> fixup reference (decode-time resolution). */
    public final Map<Integer, Patch> patches = new HashMap<>();

    public EntryPoint entry1, entry2;
    public final Map<Integer, Integer> initStatics = new LinkedHashMap<>();      // slot -> raw value
    public final Map<Integer, String> initStaticStrings = new LinkedHashMap<>(); // slot -> string
    public final List<Export> exports = new ArrayList<>();

    public final Map<Integer, Routine> routinesByOffset = new LinkedHashMap<>();

    // ======================= model =======================

    public enum PatchKind { ROUTINE, STATIC_ROUTINE, VIRTUAL, FIELD, STATIC_FIELD, CLASS, MODULE }

    public record Patch(PatchKind kind, int index) {}

    public record ModuleUse(String name, String version, boolean sibling) {}

    public record Export(String name, byte[] bytes) {}

    public static final class ClassRef {
        public int moduleOrdinal;
        public String packageName, className;
        public int b0, classOrdinal;
        public int index;       // index in classRefs table
        public String fqn() { return packageName.isEmpty() ? className : packageName + "." + className; }
    }

    public static final class MemberRef {
        public ClassRef classRef;
        public String name;
        public int typeListOff, advTypeListOff = -1;
    }

    public static final class FixupEntry {
        public MemberRef ref;
        public int[] patchOffsets;
    }

    public static final class InterfaceRef {
        public int offset;
        public int moduleOrdinal, classOrdinal;
        public String name;
        public int protoTypeListOff, returnTypeListOff;
    }

    public record EntryPoint(int classRefOff, String name, int typeListOff) {}

    /** A single type. kind: 1 bool,2 byte,3 char,4 short,5 int,6 long,10 void,11 float,12 double, 7/9 class, 8 array. */
    public static final class TypeDesc {
        public int kind;
        public int nesting;          // array dims when kind==8
        public int elemKind;         // when kind==8
        public int modOrdinal = -1, classOrdinal = -1; // when class-typed
        public ClassRef resolvedRef; // set by resolver when scan applies

        public boolean isWide() { return kind == 6 || kind == 12; }
    }

    public static final class FieldDef {
        public String name;
        public int typeListOff;
        public TypeDesc type;
        public boolean isStatic;
        public int address = -1;     // static slot (statics only)
        public int attr;
        public ClassDef owner;
        public int index;            // ordinal among instance fields of owner
    }

    public static final class Routine {
        public String name;
        public int codeOffset;       // code-segment offset of first bytecode byte
        public int codeLength;
        public int attributes;
        public int maxLocals, parmCount, maxStack, numStackMaps;
        public int protoTypeListOff, returnTypeListOff;
        public List<TypeDesc> protoTypes;   // includes receiver for instance methods
        public TypeDesc returnType;
        /**
         * JVM descriptor with the receiver already removed, for library
         * symbols supplied without a parsed type list. Null for routines
         * decoded from a .cod file.
         */
        public String resolvedDesc;
        public int[][] stackMaps;    // {codeOffsetRelative, typeListOff}
        public List<Handler> handlers = new ArrayList<>();
        public ClassDef owner;
        public int vtIndexInClass = -1; // index within owner's virtual routine table
        public Kind kind;
        public enum Kind { VIRTUAL, NONVIRTUAL, STATIC }

        public boolean isStatic() { return (attributes & 0x10) != 0; }
        public boolean isAbstract() { return (attributes & 0x20) != 0; }
        public boolean isInit() { return (attributes & 0x80) != 0; }
        public boolean isClinit() { return (attributes & 0x100) != 0; }
    }

    public record Handler(int startPC, int endPC, int handlerPC, int catchModOrd, int catchClsOrd) {}

    public static final class ClassDef {
        public String packageName, className;
        public int superModOrd, superClsOrd;
        public int staticStart, clinitOffset, initOffset, createSize, attributes;
        public int[] interfacePairs;        // flattened (mod, cls) pairs
        /**
         * Superclass name for a symbol-only class. Null uses {@code superModOrd}.
         * Empty means there is no superclass.
         */
        public String symbolSuper;
        /**
         * Interface names for a symbol-only class. Null uses {@code interfacePairs}.
         */
        public String[] symbolInterfaces;
        public final List<FieldDef> fields = new ArrayList<>();       // instance
        public final List<FieldDef> staticFields = new ArrayList<>();
        public final List<Routine> virtualRoutines = new ArrayList<>();
        public final List<Routine> nonvirtualRoutines = new ArrayList<>();
        public final List<Routine> staticRoutines = new ArrayList<>();
        public int index;                   // ordinal in module
        public CodModule module;

        public String fqn() { return packageName.isEmpty() ? className : packageName + "." + className; }
        public boolean isInterface() { return (attributes & 0x20) != 0; }
        public boolean isAbstract() { return (attributes & 0x10) != 0; }
    }

    // ======================= parsing =======================

    public static CodModule parse(String fileName, byte[] file) {
        CodModule m = new CodModule();
        m.fileName = fileName;
        ByteReader r = new ByteReader(file, 0);
        int magic = r.s4();
        if (magic != 0xFFFFC0DE) throw new IllegalArgumentException(fileName + ": bad magic " + Integer.toHexString(magic));
        r.pos = 36;
        m.fileVersion = r.u2();
        int codeSize = r.u2();
        int dataSize = r.u2();
        m.flags = r.u2();
        m.aliasFormat = m.fileVersion >= 76;
        m.code = new byte[codeSize];
        System.arraycopy(file, 44, m.code, 0, codeSize);
        m.data = new byte[dataSize];
        System.arraycopy(file, 44 + codeSize, m.data, 0, dataSize);
        m.parseDataSection();
        return m;
    }

    private void parseDataSection() {
        ByteReader r = new ByteReader(data, 0);
        dsFlags = r.u1();
        dsVersion = r.u1();
        fieldBytesUnsigned = (dsFlags & 0x10) != 0;
        int iCalls = r.u2();
        numModules = r.u1();
        int numClassDefs = r.u1();
        int exportStringsOff = r.u2();
        int dataBytesOff = r.u2();
        int initStaticOff = r.u2();
        int initStaticEnd = r.u2();
        int typeListsOff = r.u2();
        int interfaceRefsOff = r.u2();
        classRefsOff = r.u2();
        int routineFixupsOff = r.u2();
        int staticRoutineFixupsOff = r.u2();
        int virtualRoutineFixupsOff = r.u2();
        int classCodeFixupsOff = r.u2();
        int aliasesOrClassDataOff = r.u2();
        int fieldsFixupsOff = r.u2();
        int localFieldsFixupsOff = r.u2();
        int staticFieldsFixupsOff = r.u2();
        int moduleCodeOrNativeOff = r.u2();
        staticSize = r.u2();
        entry1 = readEntryPoint(r);
        entry2 = readEntryPoint(r);
        if (r.pos != 52) throw new IllegalStateException("header size " + r.pos);

        // class def offset table
        int[] classDefOffs = new int[numClassDefs];
        for (int i = 0; i < numClassDefs; i++) classDefOffs[i] = r.u2();

        // module table: names then versions
        int[] moduleNameOffs = new int[numModules];
        for (int i = 0; i < numModules; i++) moduleNameOffs[i] = r.u2();
        int[] moduleVerOffs = new int[numModules];
        for (int i = 0; i < numModules; i++) moduleVerOffs[i] = r.u2();

        // siblings table (alias format): literal-name offsets until aliases table
        boolean[] isSibling = new boolean[numModules];
        if (aliasFormat) {
            while (r.pos < aliasesOrClassDataOff) {
                int off = r.u2();
                for (int i = 1; i < numModules; i++) {
                    if (moduleNameOffs[i] == off) isSibling[i] = true;
                }
            }
            // aliases table: skip
            r.pos = aliasesOrClassDataOff;
            while (r.pos < exportStringsOff) r.u2();
        }
        for (int i = 0; i < numModules; i++) {
            modules.add(new ModuleUse(rawString(moduleNameOffs[i]), rawString(moduleVerOffs[i]), isSibling[i]));
        }

        // exports
        r.pos = exportStringsOff;
        while (r.pos < dataBytesOff) {
            int nameId = r.u2();
            int len = r.u2();
            int off = r.u2();
            byte[] b = new byte[len];
            System.arraycopy(data, off, b, 0, len);
            exports.add(new Export(identifier(nameId), b));
        }

        // initialized static data
        r.pos = initStaticOff;
        boolean stringMode = false;
        while (r.pos < initStaticEnd) {
            int addr = r.u2();
            int value = r.s4();
            if (addr == 0xFFFF && !stringMode) { stringMode = true; continue; }
            if (stringMode) initStaticStrings.put(addr, literal(value));
            else initStatics.put(addr, value);
        }

        // class refs
        r.pos = classRefsOff;
        while (r.pos < routineFixupsOff) {
            r.align(2);
            if (r.pos >= routineFixupsOff) break;
            ClassRef cr = new ClassRef();
            cr.index = classRefs.size();
            cr.moduleOrdinal = r.u2();
            cr.packageName = identifier(r.u2());
            cr.className = identifier(r.u2());
            cr.b0 = r.u1();
            cr.classOrdinal = r.u1();
            classRefs.add(cr);
        }

        // interface method refs (referenced from code by their data-section offset)
        r.pos = interfaceRefsOff;
        while (r.pos < classRefsOff) {
            int off = r.pos;
            InterfaceRef ir = new InterfaceRef();
            ir.offset = off;
            ir.moduleOrdinal = r.u1();
            ir.classOrdinal = r.u1();
            ir.name = identifier(r.u2());
            ir.protoTypeListOff = r.u2();
            ir.returnTypeListOff = r.u2();
            interfaceRefs.add(ir);
            interfaceRefsByOffset.put(off, ir);
        }

        // fixup tables, each positioned from the header
        r.pos = routineFixupsOff;
        readFixupTable(r, routineFixups, true, PatchKind.ROUTINE);
        r.pos = staticRoutineFixupsOff;
        readFixupTable(r, staticRoutineFixups, true, PatchKind.STATIC_ROUTINE);
        r.pos = virtualRoutineFixupsOff;
        readFixupTable(r, virtualRoutineFixups, true, PatchKind.VIRTUAL);
        r.pos = classCodeFixupsOff;
        readClassFixupTable(r, PatchKind.CLASS);                    // classCodeFixups
        r.pos = fieldsFixupsOff;
        readFixupTable(r, fieldFixups, false, PatchKind.FIELD);     // fieldsFixups
        r.pos = localFieldsFixupsOff;
        readLocalFieldFixupTable(r);                                 // localFieldsFixups (same index space)
        r.pos = staticFieldsFixupsOff;
        readFixupTable(r, staticFieldFixups, false, PatchKind.STATIC_FIELD);
        if (aliasFormat) {
            r.pos = moduleCodeOrNativeOff;
            readClassFixupTable(r, PatchKind.MODULE);               // moduleCodeFixups
        }

        // class defs
        for (int i = 0; i < numClassDefs; i++) {
            classes.add(parseClassDef(classDefOffs[i], i));
        }
    }

    private EntryPoint readEntryPoint(ByteReader r) {
        int classRefOff = r.u2();
        int nameId = r.u2();
        int typeListOff = r.u2();
        if (classRefOff == 0 && nameId == 0) return null;
        return new EntryPoint(classRefOff, identifier(nameId), typeListOff);
    }

    private void readFixupTable(ByteReader r, List<FixupEntry> out, boolean advanced, PatchKind kind) {
        r.align(2);
        int count = r.s2();
        if (count < 0) count = -count;
        boolean adv = advanced && dsVersion >= 6;
        for (int i = 0; i < count; i++) {
            r.align(2);
            FixupEntry e = new FixupEntry();
            MemberRef mr = new MemberRef();
            int crOff = r.u2();
            mr.classRef = classRefAt(crOff);
            mr.name = identifier(r.u2());
            mr.typeListOff = r.u2();
            if (adv) mr.advTypeListOff = r.u2();
            e.ref = mr;
            e.patchOffsets = readPatchList(r);
            int idx = out.size();
            out.add(e);
            if (kind != null) {
                for (int off : e.patchOffsets) patches.put(off, new Patch(kind, idx));
            }
        }
    }

    /** localFieldsFixups: MemberRefLocal items, appended to the fieldFixups index space. */
    private void readLocalFieldFixupTable(ByteReader r) {
        r.align(2);
        int count = r.u2();
        for (int i = 0; i < count; i++) {
            FixupEntry e = new FixupEntry();
            MemberRef mr = new MemberRef();
            int clsOrd = r.u1();
            int fieldIdx = r.u1();
            ClassRef cr = new ClassRef();
            cr.moduleOrdinal = 0;
            cr.classOrdinal = clsOrd;
            ClassDef cd = null; // classes not parsed yet; resolve by ordinal lazily
            cr.packageName = "";
            cr.className = "#local" + clsOrd;
            mr.classRef = cr;
            mr.name = "#localfield" + fieldIdx;
            mr.typeListOff = -1 - fieldIdx;  // marker: local field index
            e.ref = mr;
            e.patchOffsets = readPatchList(r);
            int idx = fieldFixups.size();
            fieldFixups.add(e);
            for (int off : e.patchOffsets) patches.put(off, new Patch(PatchKind.FIELD, idx));
        }
    }

    /** classCodeFixups / classDataFixups / moduleCodeFixups: item is a u2 address. */
    private void readClassFixupTable(ByteReader r, PatchKind kind) {
        r.align(2);
        int count = r.u2();
        for (int i = 0; i < count; i++) {
            r.align(2);
            int address = r.u2();    // CLASS: class-ref offset; MODULE: module ordinal
            int[] offs = readPatchList(r);
            if (kind == PatchKind.CLASS) {
                ClassRef cr = classRefAt(address);
                for (int off : offs) patches.put(off, new Patch(PatchKind.CLASS, cr.index));
            } else if (kind == PatchKind.MODULE) {
                for (int off : offs) patches.put(off, new Patch(PatchKind.MODULE, address));
            }
        }
    }

    private int[] readPatchList(ByteReader r) {
        if (aliasFormat) {
            int extent = r.varint();
            int end = r.pos + extent;
            List<Integer> offs = new ArrayList<>();
            int acc = 0;
            while (r.pos < end) {
                acc += r.varint();
                offs.add(acc);
            }
            int[] a = new int[offs.size()];
            for (int i = 0; i < a.length; i++) a[i] = offs.get(i);
            return a;
        } else {
            int n = r.u2();
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = r.u2();
            return a;
        }
    }

    private ClassRef classRefAt(int offset) {
        int rel = offset - classRefsOff;
        if (rel < 0 || rel % 8 != 0 || rel / 8 >= classRefs.size()) {
            throw new IllegalStateException("bad class ref offset " + offset + " (table at " + classRefsOff + ")");
        }
        return classRefs.get(rel / 8);
    }

    private ClassDef parseClassDef(int off, int index) {
        ByteReader r = new ByteReader(data, off);
        ClassDef c = new ClassDef();
        c.module = this;
        c.index = index;
        c.packageName = identifier(r.u2());
        c.className = identifier(r.u2());
        c.superModOrd = r.u1();
        c.superClsOrd = r.u1();
        c.staticStart = r.u2();
        c.clinitOffset = r.u2();
        c.initOffset = r.u2();
        c.createSize = r.u2();
        r.u2(); // secureIndex
        r.u2(); // index
        r.u2(); // codeStart
        r.u2(); // codeEnd
        c.attributes = r.u2();
        int offVirtual = r.u2() + off;
        int offNonVirtual = r.u2() + off;
        int offStatic = r.u2() + off;
        int offFields = r.u2() + off;
        int offStaticFields = r.u2() + off;
        int offInterfaces = r.u2() + off;
        int offFieldAttrs = r.u2() + off;
        int offStaticFieldAttrs = r.u2() + off;

        // routine tables
        readRoutineTable(c, offVirtual, offNonVirtual, Routine.Kind.VIRTUAL, c.virtualRoutines);
        readRoutineTable(c, offNonVirtual, offStatic, Routine.Kind.NONVIRTUAL, c.nonvirtualRoutines);
        readRoutineTable(c, offStatic, offFields, Routine.Kind.STATIC, c.staticRoutines);

        // instance fields: 4 bytes each
        int nFields = (offStaticFields - offFields) / 4;
        ByteReader fr = new ByteReader(data, offFields);
        for (int i = 0; i < nFields; i++) {
            FieldDef f = new FieldDef();
            f.owner = c;
            f.index = i;
            f.name = identifier(fr.u2());
            if (f.name.isEmpty()) f.name = "field_" + index + "_" + i;
            f.typeListOff = fr.u2();
            f.type = firstType(f.typeListOff);
            c.fields.add(f);
        }
        // static fields: 6 bytes each
        int nStatics = (offInterfaces - offStaticFields) / 6;
        fr = new ByteReader(data, offStaticFields);
        for (int i = 0; i < nStatics; i++) {
            FieldDef f = new FieldDef();
            f.owner = c;
            f.isStatic = true;
            f.index = i;
            f.name = identifier(fr.u2());
            f.typeListOff = fr.u2();
            f.address = fr.u2();
            if (f.name.isEmpty()) f.name = "static_" + f.address;
            f.type = firstType(f.typeListOff);
            c.staticFields.add(f);
        }
        // interfaces
        int nIfaces = (offFieldAttrs - offInterfaces) / 2;
        fr = new ByteReader(data, offInterfaces);
        c.interfacePairs = new int[nIfaces * 2];
        for (int i = 0; i < nIfaces; i++) {
            c.interfacePairs[i * 2] = fr.u1();
            c.interfacePairs[i * 2 + 1] = fr.u1();
        }
        // field attribute bytes
        fr = new ByteReader(data, offFieldAttrs);
        for (int i = 0; i < nFields; i++) c.fields.get(i).attr = fr.u1();
        fr = new ByteReader(data, offStaticFieldAttrs);
        for (int i = 0; i < nStatics; i++) c.staticFields.get(i).attr = fr.u1();
        return c;
    }

    private void readRoutineTable(ClassDef c, int from, int to, Routine.Kind kind, List<Routine> out) {
        ByteReader r = new ByteReader(data, from);
        int n = (to - from) / 2;
        for (int i = 0; i < n; i++) {
            int codeOff = r.u2();
            if (codeOff == 0xFFFF) { out.add(null); continue; }  // abstract / absent
            Routine rt = parseRoutine(codeOff);
            rt.owner = c;
            rt.kind = kind;
            if (kind == Routine.Kind.VIRTUAL) rt.vtIndexInClass = i;
            out.add(rt);
        }
    }

    private Routine parseRoutine(int codeOff) {
        Routine cached = routinesByOffset.get(codeOff);
        if (cached != null) return cached;
        Routine rt = new Routine();
        rt.codeOffset = codeOff;
        int disc = code[codeOff - 5] & 0xFF;
        int headerStart;
        if (disc > 1) {
            // compact 9-byte header
            ByteReader r = new ByteReader(code, codeOff - 9);
            headerStart = codeOff - 9;
            rt.returnTypeListOff = r.u2();
            rt.protoTypeListOff = r.u2();
            int codeSizeByte = r.u1();
            rt.codeLength = codeSizeByte - 2;
            rt.attributes = r.u1();
            rt.name = identifier(r.u2());
            int nlps = r.u1();
            rt.numStackMaps = (nlps >> 6) & 3;
            rt.maxLocals = (nlps >> 4) & 3;
            rt.parmCount = (nlps >> 2) & 3;
            rt.maxStack = nlps & 3;
        } else {
            ByteReader r = new ByteReader(code, codeOff - 14);
            headerStart = codeOff - 14;
            rt.name = identifier(r.u2());
            rt.protoTypeListOff = r.u2();
            rt.returnTypeListOff = r.u2();
            rt.codeLength = r.u2();
            rt.attributes = r.u2();
            rt.numStackMaps = r.u1();
            rt.maxLocals = r.u1();
            rt.parmCount = r.u1();
            rt.maxStack = r.u1();
        }
        if (rt.name.isEmpty()) {
            // anonymous/synthetic routine: synthesize a stable name
            rt.name = rt.isClinit() ? "<clinit>" : rt.isInit() ? "<init>" : "routine_" + codeOff;
        }
        rt.protoTypes = typeList(rt.protoTypeListOff);
        List<TypeDesc> ret = typeList(rt.returnTypeListOff);
        rt.returnType = ret.isEmpty() ? null : ret.get(0);
        // stack maps precede the header
        rt.stackMaps = new int[rt.numStackMaps][2];
        ByteReader sm = new ByteReader(code, headerStart - 4 * rt.numStackMaps);
        for (int i = 0; i < rt.numStackMaps; i++) {
            rt.stackMaps[i][0] = sm.u2();
            rt.stackMaps[i][1] = sm.u2();
        }
        // exception handlers follow the code; PCs are absolute code-segment offsets
        if ((rt.attributes & 0x40) != 0) {
            ByteReader hr = new ByteReader(code, codeOff + rt.codeLength);
            while (true) {
                int start = hr.u2();
                if (start == 0xFFFF) break;
                int end = hr.u2();
                int handler = hr.u2();
                int mod = hr.u1();
                int cls = hr.u1();
                rt.handlers.add(new Handler(start - codeOff, end - codeOff, handler - codeOff, mod, cls));
            }
        }
        routinesByOffset.put(codeOff, rt);
        return rt;
    }

    // ---- string pool ----

    /** Raw NUL-terminated 8-bit string (module names/versions are literals, not identifiers). */
    public String rawString(int off) {
        StringBuilder sb = new StringBuilder();
        for (int i = off; i < data.length && data[i] != 0; i++) sb.append((char) (data[i] & 0xFF));
        return sb.toString();
    }

    public String identifier(int off) {
        if (off == 0 || off >= data.length) return "";
        return Idents.decode(data, off);
    }

    /** Decode a string literal (ldc target) at a pool offset. */
    public String literal(int off) {
        // 4-byte header precedes the character data
        int w = ByteReader.s4(data, off - 4);
        if ((w >>> 28) == 0xD) {
            int type = (w >> 17) & 0xF;
            int count = w & 0x1FFFF;
            if (type == 3) { // UTF-16
                char[] ch = new char[count];
                for (int i = 0; i < count; i++) ch[i] = (char) ByteReader.u2(data, off + i * 2);
                return new String(ch);
            } else {
                char[] ch = new char[count];
                for (int i = 0; i < count; i++) ch[i] = (char) (data[off + i] & 0xFF);
                return new String(ch);
            }
        }
        // fall back: NUL-terminated 8-bit
        StringBuilder sb = new StringBuilder();
        for (int i = off; i < data.length && data[i] != 0; i++) sb.append((char) (data[i] & 0xFF));
        return sb.toString();
    }

    public byte[] dataBytes(int off, int len) {
        byte[] b = new byte[len];
        System.arraycopy(data, off, b, 0, len);
        return b;
    }

    // ---- type lists ----

    private final Map<Integer, List<TypeDesc>> typeListCache = new HashMap<>();

    public List<TypeDesc> typeList(int off) {
        return typeListCache.computeIfAbsent(off, this::parseTypeList);
    }

    public TypeDesc firstType(int off) {
        List<TypeDesc> l = typeList(off);
        return l.isEmpty() ? null : l.get(0);
    }

    private List<TypeDesc> parseTypeList(int off) {
        List<TypeDesc> items = new ArrayList<>();
        ByteReader r = new ByteReader(data, off);
        int b = r.u1();
        int len;
        if ((b & 0x80) == 0) {
            len = (b & 0x70) >> 4;
        } else {
            len = b & 0x7F;
            int b2 = r.u1();
            if ((len & 0x40) != 0) {
                len = ((len & ~0x40) << 4) + ((b2 & 0xF0) >> 4);
            }
            len--;
            b = b2;
        }
        if (len > 0) {
            len--;
            int end = r.pos + len;
            items.add(readTypeItem(r, b & 0xF));
            while (r.pos < end) {
                int tag = r.u1();
                TypeDesc t = readTypeItem(r, tag & 0xF);
                int rep = tag >> 4;
                for (int i = 0; i <= rep; i++) items.add(t);
            }
        }
        return items;
    }

    private TypeDesc readTypeItem(ByteReader r, int kind) {
        TypeDesc t = new TypeDesc();
        t.kind = kind;
        switch (kind) {
            case 1: case 2: case 3: case 4: case 5: case 6: case 10: case 11: case 12:
                break;
            case 7: case 9:
                t.modOrdinal = r.u1();
                t.classOrdinal = r.u1();
                break;
            case 8:
                t.nesting = r.u1();
                t.elemKind = r.u1();
                if (t.elemKind == 7) {
                    t.modOrdinal = r.u1();
                    t.classOrdinal = r.u1();
                }
                break;
            default:
                throw new IllegalStateException("bad type kind " + kind + " at " + (r.pos - 1));
        }
        return t;
    }

    /** findClassDef scan: classRefs[cls], [cls+256], ... matching module ordinal. */
    public ClassRef scanClassRef(int modOrdinal, int classOrdinal) {
        for (int i = classOrdinal; i < classRefs.size(); i += 256) {
            if (classRefs.get(i).moduleOrdinal == modOrdinal) return classRefs.get(i);
        }
        return null;
    }
}
