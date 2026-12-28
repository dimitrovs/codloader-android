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

/** RIM VM opcode numbers (see refs/OPCODES.md). */
public final class Op {
    public static final int INVOKEVIRTUAL = 1, INVOKEINTERFACE = 2, INVOKENONVIRTUAL = 3,
        INVOKENONVIRTUAL_LIB = 4, INVOKESPECIAL = 5, INVOKESPECIAL_LIB = 6, INVOKESTATIC = 7,
        INVOKESTATIC_LIB = 8, IINVOKENATIVE = 9, INVOKENATIVE = 10, LINVOKENATIVE = 11,
        JUMPSPECIAL = 12, JUMPSPECIAL_LIB = 13, ENTER = 14, ENTER_WIDE = 15, XENTER = 16,
        XENTER_WIDE = 17, SYNCH = 18, SYNCH_STATIC = 19, CLINIT_WAIT = 20, IRETURN_BIPUSH = 21,
        IRETURN_SIPUSH = 22, IRETURN_IIPUSH = 23, IRETURN = 24, IRETURN_FIELD = 25,
        IRETURN_FIELD_WIDE = 26, ARETURN = 27, ARETURN_FIELD = 28, ARETURN_FIELD_WIDE = 29,
        LRETURN = 30, RETURN = 31, CLINIT_RETURN = 32, NOENTER_RETURN = 33, ACONST_NULL = 34,
        ICONST_0 = 35, BIPUSH = 36, SIPUSH = 37, IIPUSH = 38, LIPUSH = 39, LDC = 40,
        LDC_UNICODE = 42, ICONST_1 = 44, ARRAYINIT = 45, TABLESWITCH = 47, ILOAD = 49,
        ILOAD_WIDE = 50, ALOAD = 51, ALOAD_WIDE = 52, LLOAD = 53, LLOAD_WIDE = 54,
        ILOAD_0 = 55, ALOAD_0 = 63, ISTORE = 71, ISTORE_WIDE = 72, ASTORE = 73,
        ASTORE_WIDE = 74, LSTORE = 75, LSTORE_WIDE = 76, ISTORE_0 = 77, ASTORE_0 = 85,
        PUTFIELD_RETURN = 93, PUTFIELD_RETURN_WIDE = 94, PUTFIELD = 95, PUTFIELD_WIDE = 96,
        LPUTFIELD = 97, LPUTFIELD_WIDE = 98, GETFIELD = 99, GETFIELD_WIDE = 100,
        LGETFIELD = 101, LGETFIELD_WIDE = 102, ALOAD_0_GETFIELD = 103, ALOAD_0_GETFIELD_WIDE = 104,
        PUTSTATIC = 105, PUTSTATIC_LIB = 106, LPUTSTATIC = 107, LPUTSTATIC_LIB = 108,
        GETSTATIC = 109, GETSTATIC_LIB = 110, LGETSTATIC = 111, LGETSTATIC_LIB = 112,
        I2B = 113, I2S = 114, I2C = 115, I2L = 116, L2I = 117, INEG = 118, LNEG = 119,
        IINC = 120, IINC_WIDE = 121, IADD = 122, LADD = 123, ISUB = 124, LSUB = 125,
        IMUL = 126, LMUL = 127, IDIV = 128, LDIV = 129, IREM = 130, LREM = 131,
        IAND = 132, LAND = 133, IOR = 134, LOR = 135, IXOR = 136, LXOR = 137,
        ISHL = 138, LSHL = 139, ISHR = 140, LSHR = 141, IUSHR = 142, LUSHR = 143, LCMP = 144,
        IF_ICMPEQ = 145, IF_ACMPEQ = 146, IFEQ = 147, IF_ICMPNE = 148, IF_ACMPNE = 149,
        IFNE = 150, IF_ICMPGT = 151, IFGT = 152, IF_ICMPGE = 153, IFGE = 154,
        IF_ICMPLT = 155, IFLT = 156, IF_ICMPLE = 157, IFLE = 158, IFNULL = 159,
        IFNONNULL = 160, GOTO = 161, GOTO_W = 162, LOOKUPSWITCH_SHORT = 163, LOOKUPSWITCH = 164,
        NEWARRAY = 165, MULTIANEWARRAY = 166, ARRAYLENGTH = 167, NEWARRAY_OBJECT = 168,
        NEWARRAY_OBJECT_LIB = 169, MULTIANEWARRAY_OBJECT = 170, MULTIANEWARRAY_OBJECT_LIB = 171,
        BALOAD = 172, SALOAD = 173, CALOAD = 174, IALOAD = 175, AALOAD = 176, LALOAD = 177,
        BASTORE = 178, CASTORE = 179, SASTORE = 180, IASTORE = 181, AASTORE = 182, LASTORE = 183,
        NEW = 184, NEW_LIB = 185, CLINIT = 186, CLINIT_LIB = 187, ATHROW = 188,
        INSTANCEOF_ARRAY = 189, CHECKCAST_ARRAY = 190, INSTANCEOF = 191, INSTANCEOF_LIB = 192,
        CHECKCAST = 193, CHECKCAST_LIB = 194, CHECKCASTBRANCH = 195, CHECKCASTBRANCH_LIB = 196,
        CHECKCASTBRANCH_ARRAY = 197, INSTANCEOF_ARRAYOBJECT = 198, INSTANCEOF_ARRAYOBJECT_LIB = 199,
        CHECKCAST_ARRAYOBJECT = 200, CHECKCAST_ARRAYOBJECT_LIB = 201, MONITORENTER = 202,
        MONITOREXIT = 203, NOP = 204, POP = 205, POP2 = 206, DUP = 207, DUP2 = 208,
        DUP_X1 = 209, DUP_X2 = 210, DUP2_X1 = 211, DUP2_X2 = 212, SWAP = 213, ISREAL = 215,
        PREFIX = 216, STRINGLENGTH = 217, STRINGALOAD = 218, INVOKESTATICQC = 219,
        INVOKESTATICQC_LIB = 220, ENTER_NARROW = 221, INVOKEVIRTUAL_SHORT = 222, LDC_NULLSTR = 223,
        HALT = 250, THREADDEATH = 251,
        FADD = 256, DADD = 257, FSUB = 258, DSUB = 259, FMUL = 260, DMUL = 261, FDIV = 262,
        DDIV = 263, FREM = 264, DREM = 265, FNEG = 266, DNEG = 267, I2F = 268, I2D = 269,
        L2F = 270, L2D = 271, F2I = 272, F2L = 273, F2D = 274, D2I = 275, D2L = 276,
        D2F = 277, FCMPL = 278, FCMPG = 279, DCMPL = 280, DCMPG = 281, STRINGARRAYINIT = 282;

    public static final String[] NAMES = new String[512];
    static {
        String[] base = {
            "breakpoint","invokevirtual","invokeinterface","invokenonvirtual","invokenonvirtual_lib","invokespecial","invokespecial_lib","invokestatic","invokestatic_lib","iinvokenative",
            "invokenative","linvokenative","jumpspecial","jumpspecial_lib","enter","enter_wide","xenter","xenter_wide","synch","synch_static",
            "clinit_wait","ireturn_bipush","ireturn_sipush","ireturn_iipush","ireturn","ireturn_field","ireturn_field_wide","areturn","areturn_field","areturn_field_wide",
            "lreturn","return","clinit_return","noenter_return","aconst_null","iconst_0","bipush","sipush","iipush","lipush",
            "ldc","unused_29","ldc_unicode","unused_2b","iconst_1","arrayinit","unused_2e","tableswitch","unused_30","iload",
            "iload_wide","aload","aload_wide","lload","lload_wide","iload_0","iload_1","iload_2","iload_3","iload_4",
            "iload_5","iload_6","iload_7","aload_0","aload_1","aload_2","aload_3","aload_4","aload_5","aload_6",
            "aload_7","istore","istore_wide","astore","astore_wide","lstore","lstore_wide","istore_0","istore_1","istore_2",
            "istore_3","istore_4","istore_5","istore_6","istore_7","astore_0","astore_1","astore_2","astore_3","astore_4",
            "astore_5","astore_6","astore_7","putfield_return","putfield_return_wide","putfield","putfield_wide","lputfield","lputfield_wide","getfield",
            "getfield_wide","lgetfield","lgetfield_wide","aload_0_getfield","aload_0_getfield_wide","putstatic","putstatic_lib","lputstatic","lputstatic_lib","getstatic",
            "getstatic_lib","lgetstatic","lgetstatic_lib","i2b","i2s","i2c","i2l","l2i","ineg","lneg",
            "iinc","iinc_wide","iadd","ladd","isub","lsub","imul","lmul","idiv","ldiv",
            "irem","lrem","iand","land","ior","lor","ixor","lxor","ishl","lshl",
            "ishr","lshr","iushr","lushr","lcmp","if_icmpeq","if_acmpeq","ifeq","if_icmpne","if_acmpne",
            "ifne","if_icmpgt","ifgt","if_icmpge","ifge","if_icmplt","iflt","if_icmple","ifle","ifnull",
            "ifnonnull","goto","goto_w","lookupswitch_short","lookupswitch","newarray","multianewarray","arraylength","newarray_object","newarray_object_lib",
            "multianewarray_object","multianewarray_object_lib","baload","saload","caload","iaload","aaload","laload","bastore","castore",
            "sastore","iastore","aastore","lastore","new","new_lib","clinit","clinit_lib","athrow","instanceof_array",
            "checkcast_array","instanceof","instanceof_lib","checkcast","checkcast_lib","checkcastbranch","checkcastbranch_lib","checkcastbranch_array","instanceof_arrayobject","instanceof_arrayobject_lib",
            "checkcast_arrayobject","checkcast_arrayobject_lib","monitorenter","monitorexit","nop","pop","pop2","dup","dup2","dup_x1",
            "dup_x2","dup2_x1","dup2_x2","swap","unused_d6","isreal","op01xx","stringlength","stringaload","invokestaticqc",
            "invokestaticqc_lib","enter_narrow","invokevirtual_short","ldc_nullstr"
        };
        for (int i = 0; i < base.length; i++) NAMES[i] = base[i];
        NAMES[250] = "halt"; NAMES[251] = "threaddeath";
        String[] ext = {"fadd","dadd","fsub","dsub","fmul","dmul","fdiv","ddiv","frem","drem",
            "fneg","dneg","i2f","i2d","l2f","l2d","f2i","f2l","f2d","d2i","d2l","d2f",
            "fcmpl","fcmpg","dcmpl","dcmpg","stringarrayinit"};
        for (int i = 0; i < ext.length; i++) NAMES[256 + i] = ext[i];
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i] == null) NAMES[i] = "op_" + i;
    }

    private Op() {}
}
