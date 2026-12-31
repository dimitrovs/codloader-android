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

import dev.codloader.cod.CodContainer;
import dev.codloader.cod.CodModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The linking universe: all loaded COD modules (app modules that will be
 * translated, plus system/library modules used only as a symbol database),
 * with class resolution, vtable construction and descriptor building.
 */
public final class World {

    private final Path libDir;                      // simulator Java directory
    public final Map<String, CodModule> modulesByName = new LinkedHashMap<>();
    final Map<String, Boolean> isAppModule = new HashMap<>();
    final Map<String, ClassInfo> classesByFqn = new LinkedHashMap<>();
    private final Map<CodModule, Map<Integer, ClassInfo>> classByOrdinal = new HashMap<>();

    public World(Path libDir) {
        this.libDir = libDir;
    }

    // ---------------- loading ----------------

    /** Load an app container (.cod zip or raw); its classes get translated. */
    public void loadApp(Path container) throws IOException {
        for (CodModule m : CodContainer.open(container)) {
            register(m, true);
        }
    }

    private void register(CodModule m, boolean app) {
        String name = m.fileName.endsWith(".cod") ? m.fileName.substring(0, m.fileName.length() - 4) : m.fileName;
        if (modulesByName.containsKey(name)) return;
        modulesByName.put(name, m);
        isAppModule.put(name, app);
        Map<Integer, ClassInfo> ords = new HashMap<>();
        classByOrdinal.put(m, ords);
        for (CodModule.ClassDef c : m.classes) {
            ClassInfo ci = new ClassInfo(this, m, c, app);
            classesByFqn.putIfAbsent(c.fqn(), ci);
            ords.put(c.index, ci);
        }
    }

    public boolean isApp(CodModule m) {
        String name = moduleName(m);
        return Boolean.TRUE.equals(isAppModule.get(name));
    }

    static String moduleName(CodModule m) {
        return m.fileName.endsWith(".cod") ? m.fileName.substring(0, m.fileName.length() - 4) : m.fileName;
    }

    /** Load a library module container by module name (e.g. net_rim_cldc-3 -> net_rim_cldc.cod). */
    CodModule loadModule(String name) {
        CodModule m = modulesByName.get(name);
        if (m != null) return m;
        // sibling names map to their base container file
        String base = name.replaceFirst("-\\d+$", "");
        Path p = libDir.resolve(base + ".cod");
        if (!Files.isRegularFile(p)) {
            if ("net_rim_cldc".equals(base)) {
                installBuiltinCldc();
                CodModule installed = modulesByName.get("net_rim_cldc");
                if (installed == null) {
                    throw new IllegalStateException("built-in net_rim_cldc symbols failed to register");
                }
                if (!name.equals("net_rim_cldc")) modulesByName.put(name, installed);
                return installed;
            }
            if ("net_rim_ui_alpha".equals(base)) {
                installBuiltinUiAlpha();
                CodModule installed = modulesByName.get(name);
                if (installed == null) {
                    throw new IllegalStateException("built-in net_rim_ui_alpha symbols have no module " + name);
                }
                return installed;
            }
            if (isBuiltinSyslib(base)) {
                installBuiltinSyslib(base);
                CodModule installed = modulesByName.get(name);
                if (installed == null) {
                    throw new IllegalStateException("built-in " + base + " symbols have no module " + name);
                }
                return installed;
            }
            throw new IllegalStateException("module not found: " + name + " (looked at " + p + ")");
        }
        try {
            for (CodModule mod : CodContainer.open(p)) {
                register(mod, false);
            }
        } catch (IOException e) {
            throw new RuntimeException("loading " + p, e);
        }
        m = modulesByName.get(name);
        if (m == null) throw new IllegalStateException("container " + p + " did not provide module " + name);
        return m;
    }

    // ---------------- class resolution ----------------

    /** Resolve a (moduleOrdinal, classOrdinal) pair appearing in module m's structures. */
    public ClassInfo resolve(CodModule m, int modOrd, int clsOrd) {
        if (modOrd == 255) return null;
        if (modOrd == 0) {
            ClassInfo ci = classByOrdinal.get(m).get(clsOrd);
            if (ci == null) throw new IllegalStateException("no local class " + clsOrd + " in " + m.fileName);
            return ci;
        }
        CodModule.ModuleUse use = m.modules.get(modOrd);
        if (use.sibling()) {
            CodModule sib = loadModule(use.name());
            ClassInfo ci = classByOrdinal.get(sib).get(clsOrd);
            if (ci == null) throw new IllegalStateException("no class " + clsOrd + " in sibling " + use.name());
            return ci;
        }
        // foreign non-sibling: ordinal is the low byte of a class-ref index
        CodModule.ClassRef cr = m.scanClassRef(modOrd, clsOrd);
        if (cr == null) {
            throw new IllegalStateException("unresolvable class (mod=" + modOrd + ",ord=" + clsOrd + ") in " + m.fileName);
        }
        return resolve(m, cr);
    }

    /** Resolve a class ref of module m to a ClassInfo (loading the foreign module). */
    public ClassInfo resolve(CodModule m, CodModule.ClassRef cr) {
        if (cr.moduleOrdinal == 0) {
            // local refs resolve by NAME (the ordinal byte is not maintained for module 0)
            ClassInfo ci = classesByFqn.get(cr.fqn());
            if (ci != null) return ci;
            return classByOrdinal.get(m).get(cr.classOrdinal);
        }
        String fqn = cr.fqn();
        ClassInfo ci = classesByFqn.get(fqn);
        if (ci != null) return ci;
        CodModule.ModuleUse use = m.modules.get(cr.moduleOrdinal);
        loadContainerOf(use.name());
        ci = classesByFqn.get(fqn);
        if (ci == null) {
            // some refs point at classes living in another sibling of the same container family
            throw new IllegalStateException("class " + fqn + " not found in module " + use.name());
        }
        return ci;
    }

    private void loadContainerOf(String name) {
        loadModule(name);
    }

    /**
     * Register the project-owned net_rim_cldc symbol database when the
     * copyrighted container is not in the library directory. Application
     * cod files import that container by name and resolve classes by name,
     * so every sibling name shares this one module.
     */
    private void installBuiltinCldc() {
        if (modulesByName.containsKey("net_rim_cldc")) return;
        register(CldcSymbols.create(), false);
    }

    /**
     * Register the project-owned net_rim_ui_alpha symbol database when the
     * copyrighted container is not in the library directory. The two sibling
     * modules keep their own class ordinals. A present file is loaded instead.
     */
    private void installBuiltinUiAlpha() {
        if (modulesByName.containsKey("net_rim_ui_alpha")) return;
        for (CodModule m : UiAlphaSymbols.create()) register(m, false);
    }

    /**
     * Containers whose project-owned symbol tables replace the file when it
     * is absent. A present file is loaded instead and stays in control.
     */
    private static boolean isBuiltinSyslib(String base) {
        return "net_rim_os".equals(base)
                || "net_rim_media_api".equals(base)
                || "net_rim_bb_framework_api".equals(base)
                || "net_rim_device_api_games".equals(base)
                || "net_rim_bb_browser".equals(base);
    }

    /** Register one built-in container. Sibling names share that container's modules. */
    private void installBuiltinSyslib(String base) {
        if (modulesByName.containsKey(base)) return;
        for (CodModule m : SyslibSymbols.create(base)) register(m, false);
    }

    public ClassInfo byFqn(String fqn) {
        return classesByFqn.get(fqn);
    }

    /** All app class FQNs (translation targets). */
    public List<String> appClassNames() {
        List<String> out = new ArrayList<>();
        for (CodModule m : modulesByName.values()) {
            if (!isApp(m)) continue;
            for (CodModule.ClassDef c : m.classes) out.add(c.fqn());
        }
        return out;
    }

    /** Entry-point class FQN from the first app module that declares one. */
    public String entryClassFqn() {
        for (CodModule m : modulesByName.values()) {
            if (!isApp(m) || m.entry1 == null) continue;
            CodModule.ClassRef cr = null;
            int rel = m.entry1.classRefOff();
            try {
                ClassInfo ci = resolveEntryClass(m, rel);
                if (ci != null && m.entry1.name().equals("main")) return ci.fqn();
            } catch (Exception ignored) {}
        }
        return null;
    }

    private ClassInfo resolveEntryClass(CodModule m, int classRefOff) {
        for (CodModule.ClassRef cr : m.classRefs) {
            if ((classRefOff - mClassRefsOff(m)) / 8 == cr.index) return resolve(m, cr);
        }
        return null;
    }

    private static int mClassRefsOff(CodModule m) {
        return m.classRefsOff;
    }

    private static final String[] FALLBACK_CONTAINERS = {
        "net_rim_cldc", "net_rim_os", "net_rim_media_api", "net_rim_bb_framework_api",
        "net_rim_device_api_games", "net_rim_ui_alpha",
    };

    /** Resolve a class by name, loading well-known library containers if needed. */
    public ClassInfo forceByFqn(String fqn) {
        ClassInfo ci = classesByFqn.get(fqn);
        if (ci != null) return ci;
        for (String c : FALLBACK_CONTAINERS) {
            try {
                loadModule(c);
            } catch (IllegalStateException ignored) {
                continue;
            }
            ci = classesByFqn.get(fqn);
            if (ci != null) return ci;
        }
        throw new IllegalStateException("class not found in any loaded container: " + fqn);
    }

    // ---------------- descriptors ----------------

    public String typeDescriptor(CodModule m, CodModule.TypeDesc t) {
        switch (t.kind) {
            case 1: return "Z";
            case 2: return "B";
            case 3: return "C";
            case 4: return "S";
            case 5: return "I";
            case 6: return "J";
            case 10: return "V";
            case 11: return "F";
            case 12: return "D";
            case 7: case 9: {
                ClassInfo ci = resolve(m, t.modOrdinal, t.classOrdinal);
                return "L" + ci.internalName() + ";";
            }
            case 8: {
                String elem;
                if (t.elemKind == 7) {
                    ClassInfo ci = resolve(m, t.modOrdinal, t.classOrdinal);
                    elem = "L" + ci.internalName() + ";";
                } else {
                    elem = typeDescriptor(m, prim(t.elemKind));
                }
                return "[".repeat(Math.max(1, t.nesting)) + elem;
            }
            default: throw new IllegalStateException("kind " + t.kind);
        }
    }

    private static CodModule.TypeDesc prim(int kind) {
        CodModule.TypeDesc t = new CodModule.TypeDesc();
        t.kind = kind;
        return t;
    }

    /**
     * Method descriptor for a routine fixup member ref.
     * AdvancedMemberRef layout: typeList = prototype (receiver-first for
     * instance methods), advTypeList = return type list.
     */
    public String memberDesc(CodModule m, CodModule.MemberRef ref, boolean isStatic) {
        List<CodModule.TypeDesc> proto = ref.typeListOff >= 0 ? m.typeList(ref.typeListOff) : List.of();
        CodModule.TypeDesc ret = ref.advTypeListOff >= 0 ? m.firstType(ref.advTypeListOff) : null;
        return methodDescriptor(m, proto, ret, !isStatic);
    }

    /** Field descriptor for a field fixup member ref (typeList = field type). */
    public String memberFieldDesc(CodModule m, CodModule.MemberRef ref) {
        CodModule.TypeDesc t = m.firstType(ref.typeListOff);
        return typeDescriptor(m, t);
    }

    /**
     * Build a JVM method descriptor from a routine's type lists.
     * The prototype list includes the receiver for instance methods; pass
     * dropFirst=true to strip it.
     */
    public String methodDescriptor(CodModule m, List<CodModule.TypeDesc> proto, CodModule.TypeDesc ret, boolean dropFirst) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = dropFirst ? 1 : 0; i < proto.size(); i++) {
            sb.append(typeDescriptor(m, proto.get(i)));
        }
        sb.append(')');
        sb.append(ret == null ? "V" : typeDescriptor(m, ret));
        return sb.toString();
    }
}
