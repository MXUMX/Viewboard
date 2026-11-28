package com.mx.viewboard;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Check the real target bytecode without starting a graphical Minecraft client. */
final class MinecraftMixinTargetsTest {
    private ClassModel target(String name) throws IOException {
        try (var input = getClass().getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(input, "Minecraft class missing: " + name);
            return ClassFile.of().parse(input.readAllBytes());
        }
    }

    private void methods(String name, String... required) throws IOException {
        var model = target(name);
        Set<String> actual = model.methods().stream().map(m -> m.methodName().stringValue()).collect(Collectors.toSet());
        for (String method : required) assertTrue(actual.contains(method), name + " missing injection target " + method);
    }

    @Test void inputAndTooltipHooksStillExist() throws IOException {
        methods("net/minecraft/client/gui/screens/options/controls/KeyBindsScreen", "keyPressed", "keyReleased", "mouseClicked");
        methods("net/minecraft/client/gui/screens/options/controls/KeyBindsList", "getRowWidth");
        methods("net/minecraft/client/gui/components/Tooltip", "toCharSequence");
        methods("net/minecraft/client/MouseHandler", "onScroll");
    }

    @Test void captureFieldsStillExist() throws IOException {
        var screen = target("net/minecraft/client/gui/screens/options/controls/KeyBindsScreen");
        Set<String> actual = screen.fields().stream().map(f -> f.fieldName().stringValue()).collect(Collectors.toSet());
        for (String field : Set.of("selectedKey", "lastPressedKey", "lastPressedModifier", "isLastKeyHeldDown", "isLastModifierHeldDown")) {
            assertTrue(actual.contains(field), "Capture shadow field missing: " + field);
        }
    }

    @Test void foregroundHookStillCallsTheExpectedScreenRenderer() throws IOException {
        var screen = target("net/minecraft/client/gui/screens/Screen");
        var render = screen.methods().stream().filter(m -> m.methodName().stringValue().equals("extractRenderStateWithTooltipAndSubtitles")).findFirst().orElseThrow();
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", render.methodType().stringValue());
        assertTrue(render.elementStream().filter(CodeModel.class::isInstance).map(CodeModel.class::cast)
            .flatMap(CodeModel::elementStream).filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
            .anyMatch(i -> i.owner().asInternalName().equals("net/minecraft/client/gui/screens/Screen")
                && i.name().stringValue().equals("extractRenderState")
                && i.type().stringValue().equals("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")),
            "Foreground popup injection point changed");
    }
}
