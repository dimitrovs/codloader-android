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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the net_rim_ui_alpha symbol modules from project-owned class and
 * virtual-slot data ({@link UiAlphaSymbolData}). Both sibling modules are
 * kept, with the original class ordinals. Supers and interfaces may live in
 * another container, so they are stored by name. The modules are a symbol
 * database: they have no bytecode and are not the original container.
 *
 * Line format, tab-separated:
 * {@code S filename}
 * {@code C fqn super|- attributes ifaces|-}
 * {@code M name descriptor}
 */
public final class UiAlphaSymbols {

    private UiAlphaSymbols() {}

    public static List<CodModule> create() {
        List<CodModule> modules = new ArrayList<>();
        Map<String, String> seen = new LinkedHashMap<>();
        CodModule module = null;
        List<ClassDraft> drafts = null;
        ClassDraft current = null;
        for (String line : UiAlphaSymbolData.lines()) {
            if (line.isEmpty()) continue;
            int tab = line.indexOf('\t');
            if (tab < 0) throw new IllegalStateException("bad symbol line: " + line);
            String tag = line.substring(0, tab);
            if (tag.equals("S")) {
                finish(module, drafts);
                String fileName = line.substring(tab + 1);
                if (fileName.isEmpty() || modules.stream().anyMatch(m -> m.fileName.equals(fileName))) {
                    throw new IllegalStateException("bad symbol module: " + line);
                }
                module = new CodModule();
                module.fileName = fileName;
                drafts = new ArrayList<>();
                current = null;
                modules.add(module);
            } else if (tag.equals("C")) {
                if (module == null) throw new IllegalStateException("class before module: " + line);
                String[] p = line.split("\t", -1);
                if (p.length != 5) throw new IllegalStateException("bad class line: " + line);
                current = new ClassDraft();
                current.fqn = p[1];
                current.superFqn = "-".equals(p[2]) ? "" : p[2];
                current.attributes = Integer.parseInt(p[3]);
                current.ifaces = "-".equals(p[4]) ? new String[0] : p[4].split(",");
                String prev = seen.putIfAbsent(current.fqn, module.fileName);
                if (prev != null) {
                    throw new IllegalStateException("duplicate symbol class " + current.fqn);
                }
                drafts.add(current);
            } else if (tag.equals("M")) {
                if (current == null) throw new IllegalStateException("method before class: " + line);
                String[] p = line.split("\t", 3);
                if (p.length != 3) throw new IllegalStateException("bad method line: " + line);
                current.methods.add(p[1]);
                current.descs.add(p[2]);
            } else {
                throw new IllegalStateException("bad symbol tag: " + line);
            }
        }
        finish(module, drafts);
        if (modules.isEmpty()) throw new IllegalStateException("ui alpha symbol table has no modules");
        return modules;
    }

    private static void finish(CodModule module, List<ClassDraft> drafts) {
        if (module == null) return;
        for (int i = 0; i < drafts.size(); i++) {
            ClassDraft d = drafts.get(i);
            CodModule.ClassDef def = new CodModule.ClassDef();
            int dot = d.fqn.lastIndexOf('.');
            def.packageName = dot < 0 ? "" : d.fqn.substring(0, dot);
            def.className = dot < 0 ? d.fqn : d.fqn.substring(dot + 1);
            def.index = i;
            def.module = module;
            def.attributes = d.attributes;
            def.interfacePairs = new int[0];
            def.superModOrd = 255;
            def.superClsOrd = 0;
            def.symbolSuper = d.superFqn;
            def.symbolInterfaces = d.ifaces;
            for (int k = 0; k < d.methods.size(); k++) {
                CodModule.Routine r = new CodModule.Routine();
                r.name = d.methods.get(k);
                r.resolvedDesc = d.descs.get(k);
                r.kind = CodModule.Routine.Kind.VIRTUAL;
                r.owner = def;
                r.vtIndexInClass = k;
                r.attributes = 0;
                r.protoTypes = List.of();
                def.virtualRoutines.add(r);
            }
            module.classes.add(def);
        }
    }

    private static final class ClassDraft {
        String fqn;
        String superFqn;
        int attributes;
        String[] ifaces;
        final List<String> methods = new ArrayList<>();
        final List<String> descs = new ArrayList<>();
    }
}
