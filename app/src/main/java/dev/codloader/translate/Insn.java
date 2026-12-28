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

/** One decoded instruction with resolved operands. */
public final class Insn {
    public int pc;            // offset relative to routine code start
    public int len;
    public int op;            // opcode (0..511, extended page >= 256)

    // operand payloads (which are valid depends on op)
    public long lconst;       // numeric immediates (bipush/sipush/iipush/lipush, iinc delta, newarray kind...)
    public int a, b, c;       // small int operands (indexes, counts, dims)
    public String str;        // ldc strings
    public int target = -1;   // branch target pc (relative to code start)
    public int[] switchKeys;
    public int[] switchTargets; // [0] = default for tableswitch handled separately
    public int defaultTarget = -1;
    public byte[] blob;       // arrayinit data
    public String[] strs;     // stringarrayinit

    // resolved references
    public CodModule.Routine routine;          // local app routine target
    public ClassInfo routineOwner;             // owner of `routine`
    public CodModule.MemberRef member;         // lib member (routine or field)
    public CodModule.InterfaceRef iface;       // invokeinterface
    public ClassInfo classRef;                 // class operand
    public ClassInfo.FieldSlot fieldSlot;      // local instance field
    public CodModule.FieldDef staticField;     // local static field target
    public ClassInfo staticFieldOwner;
    public int vtIndex = Integer.MIN_VALUE;    // invokevirtual local slot
    public int argCount;

    public Insn(int pc, int op) {
        this.pc = pc;
        this.op = op;
    }

    @Override public String toString() {
        return pc + ": " + Op.NAMES[op];
    }
}
