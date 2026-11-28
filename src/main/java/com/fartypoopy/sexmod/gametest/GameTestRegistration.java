package com.fartypoopy.sexmod.gametest;

import com.fartypoopy.sexmod.FapCraft;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers every {@link GameTest} method of {@link FapCraftGameTests} as a 1.21.5 test function and test instance. */
public final class GameTestRegistration {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, FapCraft.MOD_ID);

    private GameTestRegistration() {
    }

    private static String name(Method method) {
        return method.getName().toLowerCase(Locale.ROOT); // the names the tests had before 1.21.5
    }

    private static boolean isTest(Method method) {
        return method.isAnnotationPresent(GameTest.class) && Modifier.isStatic(method.getModifiers());
    }

    public static void register(IEventBus modEventBus) {
        for (Method method : FapCraftGameTests.class.getDeclaredMethods()) {
            if (!isTest(method)) {
                continue;
            }
            FUNCTIONS.register(name(method), () -> helper -> {
                try {
                    method.invoke(null, helper);
                } catch (InvocationTargetException exception) {
                    if (exception.getCause() instanceof RuntimeException runtime) {
                        throw runtime;
                    }
                    throw new RuntimeException(exception.getCause());
                } catch (IllegalAccessException exception) {
                    throw new RuntimeException(exception);
                }
            });
        }
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(GameTestRegistration::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        // NeoForge 21.5 also fires this on a dev runServer, after the registries are frozen
        if (System.getProperty("neoforge.enabledGameTestNamespaces") == null) { // only the game test run sets it
            return;
        }
        Map<String, Holder<TestEnvironmentDefinition<?>>> environments = new HashMap<>();
        for (Method method : FapCraftGameTests.class.getDeclaredMethods()) {
            if (!isTest(method)) {
                continue;
            }
            GameTest test = method.getAnnotation(GameTest.class);
            Holder<TestEnvironmentDefinition<?>> environment = environments.computeIfAbsent(test.batch(), batch ->
                    event.registerEnvironment(Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "batch_" + batch.toLowerCase(Locale.ROOT))));
            Identifier id = Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, name(method));
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, net.minecraft.world.level.Level.OVERWORLD, Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, test.template()),
                            test.timeoutTicks(), 0, true, Rotation.NONE, false, 1, 1, true, 0)));
        }
    }
}
