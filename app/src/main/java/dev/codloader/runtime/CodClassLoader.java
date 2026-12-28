package dev.codloader.runtime;

import android.util.Log;

import com.android.dx.cf.direct.DirectClassFile;
import com.android.dx.cf.direct.StdAttributeFactory;
import com.android.dx.command.dexer.DxContext;
import com.android.dx.dex.DexOptions;
import com.android.dx.dex.cf.CfOptions;
import com.android.dx.dex.cf.CfTranslator;
import com.android.dx.dex.file.ClassDefItem;
import com.android.dx.dex.file.DexFile;

import dalvik.system.InMemoryDexClassLoader;
import dev.codloader.translate.ClassInfo;
import dev.codloader.translate.Emitter;
import dev.codloader.translate.World;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

/**
 * Translates all app classes in a {@link World} from RIM COD bytecode to JVM
 * bytecode via {@link Emitter}, converts them in-memory to Android DEX via
 * dalvik-dx, and returns an {@link InMemoryDexClassLoader}.
 */
public final class CodClassLoader {
    private static final String TAG = "CodClassLoader";

    private CodClassLoader() {}

    public static ClassLoader create(World world, ClassLoader parent) {
        return new InMemoryDexClassLoader(ByteBuffer.wrap(buildDex(world)), parent);
    }

    private static byte[] buildDex(World world) {
        long t0 = System.currentTimeMillis();
        DexOptions dexOpts = new DexOptions();
        dexOpts.minSdkVersion = 26;
        CfOptions cfOpts = new CfOptions();
        cfOpts.optimize = false;
        cfOpts.strictNameCheck = false;

        DexFile dexFile = new DexFile(dexOpts);
        DxContext dxCtx = new DxContext();

        List<String> names = world.appClassNames();
        int ok = 0;
        int fail = 0;
        for (String fqn : names) {
            ClassInfo ci = world.byFqn(fqn);
            if (ci == null || !ci.isApp) continue;
            try {
                byte[] classBytes = new Emitter(world, ci).emit();
                String filePath = fqn.replace('.', '/') + ".class";
                DirectClassFile cf = new DirectClassFile(classBytes, filePath, false);
                cf.setAttributeFactory(StdAttributeFactory.THE_ONE);
                cf.getMagic();
                ClassDefItem cdi = CfTranslator.translate(dxCtx, cf, classBytes, cfOpts, dexOpts, dexFile);
                dexFile.add(cdi);
                ok++;
            } catch (Throwable t) {
                fail++;
                Log.w(TAG, "Failed to translate/dex class " + fqn + ": " + t, t);
            }
        }
        if (ok == 0) {
            throw new IllegalStateException("No app classes could be translated (failed=" + fail + ")");
        }
        try {
            byte[] dex = dexFile.toDex(null, false);
            Log.i(TAG, "Translated & dexed " + ok + " classes (failed=" + fail + ", "
                    + dex.length + " bytes) in " + (System.currentTimeMillis() - t0) + " ms");
            return dex;
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize DEX", e);
        }
    }
}
