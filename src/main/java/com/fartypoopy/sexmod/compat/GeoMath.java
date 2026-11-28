package com.fartypoopy.sexmod.compat;

import java.util.function.DoubleSupplier;
import software.bernie.geckolib.core.molang.MolangParser;
import software.bernie.geckolib.core.molang.expressions.MolangValue;

/** GeckoLib 4.5's {@code MathParser} calls on GeckoLib 4.4's Molang parser (Minecraft 1.20.4). */
public final class GeoMath {
    private GeoMath() {
    }

    /** Registers the variable when it is new, and reads it from {@code value} from now on. */
    public static void setVariable(String name, DoubleSupplier value) {
        MolangParser.INSTANCE.setValue(name, value);
    }

    public static MolangValue parseJson(com.google.gson.JsonElement element) throws Exception {
        return MolangParser.parseJson(element);
    }
}
