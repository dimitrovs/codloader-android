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
 * Builds the net_rim_cldc symbol module from project-owned class, member, and
 * vtable data ({@link CldcSymbolData}). The data is the whole container:
 * every class and virtual method, not the closure of one application.
 * The module is a symbol database: it has no bytecode and is not the
 * original container.
 *
 * Line format, tab-separated:
 * {@code C fqn super|- I|C ifaces|-}
 * {@code M name descriptor}
 */
public final class CldcSymbols {

    private CldcSymbols() {}

    public static CodModule create() {
        CodModule module = new CodModule();
        module.fileName = "net_rim_cldc.cod";

        List<ClassDraft> drafts = new ArrayList<>();
        ClassDraft current = null;
        for (String line : CldcSymbolData.lines()) {
            if (line.isEmpty()) continue;
            int tab = line.indexOf('\t');
            if (tab < 0) throw new IllegalStateException("bad symbol line: " + line);
            String tag = line.substring(0, tab);
            if (tag.equals("C")) {
                String[] p = line.split("\t", -1);
                if (p.length != 5) throw new IllegalStateException("bad class line: " + line);
                current = new ClassDraft();
                current.fqn = p[1];
                current.superFqn = "-".equals(p[2]) ? null : p[2];
                current.iface = "I".equals(p[3]);
                current.ifaces = "-".equals(p[4]) ? List.of() : List.of(p[4].split(","));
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

        Map<String, Integer> index = new LinkedHashMap<>();
        for (int i = 0; i < drafts.size(); i++) {
            ClassDraft d = drafts.get(i);
            if (index.putIfAbsent(d.fqn, i) != null) {
                throw new IllegalStateException("duplicate symbol class " + d.fqn);
            }
            CodModule.ClassDef def = new CodModule.ClassDef();
            int dot = d.fqn.lastIndexOf('.');
            def.packageName = dot < 0 ? "" : d.fqn.substring(0, dot);
            def.className = dot < 0 ? d.fqn : d.fqn.substring(dot + 1);
            def.index = i;
            def.module = module;
            def.attributes = d.iface ? 0x20 : 0;
            def.interfacePairs = new int[0];
            module.classes.add(def);
        }

        for (int i = 0; i < drafts.size(); i++) {
            ClassDraft d = drafts.get(i);
            CodModule.ClassDef def = module.classes.get(i);
            if (d.superFqn == null) {
                def.superModOrd = 255;
                def.superClsOrd = 0;
            } else {
                Integer si = index.get(d.superFqn);
                if (si == null) throw new IllegalStateException(d.fqn + " super not in symbol table: " + d.superFqn);
                def.superModOrd = 0;
                def.superClsOrd = si;
            }
            def.interfacePairs = new int[d.ifaces.size() * 2];
            for (int k = 0; k < d.ifaces.size(); k++) {
                Integer ii = index.get(d.ifaces.get(k));
                if (ii == null) throw new IllegalStateException(d.fqn + " interface not in symbol table: " + d.ifaces.get(k));
                def.interfacePairs[k * 2] = 0;
                def.interfacePairs[k * 2 + 1] = ii;
            }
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
        }
        return module;
    }

    private static final class ClassDraft {
        String fqn;
        String superFqn;
        boolean iface;
        List<String> ifaces = List.of();
        final List<String> methods = new ArrayList<>();
        final List<String> descs = new ArrayList<>();
    }
}
