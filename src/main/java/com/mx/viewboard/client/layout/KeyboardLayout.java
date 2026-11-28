package com.mx.viewboard.client.layout;

import com.mx.viewboard.client.keybind.KeyboardLayoutId;
import com.mx.viewboard.client.keybind.SerializedKey;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class KeyboardLayout {
    private static final String SECTION_F13 = "f13";
    private static final String SECTION_FUNCTIONS = "functions";
    private static final String SECTION_SYSTEM = "system";
    private static final float MAIN_WIDTH = 17.8F;
    private static final float SECTION_GAP = 0.8F;
    private static final float NAV_X = MAIN_WIDTH + SECTION_GAP;
    private static final float NUMPAD_X = NAV_X + 3.4F + SECTION_GAP;
    private static final float HARDWARE_WIDTH = NUMPAD_X + 4.6F;
    private static final String SECTION_MAIN = "main";
    private static final String SECTION_NAVIGATION = "navigation";
    private static final String SECTION_ARROWS = "arrows";
    private static final String SECTION_NUMPAD = "numpad";
    private static final String SECTION_MOUSE = "mouse";
    private static final String SECTION_CUSTOM = "custom";

    private static final List<SlotDefinition> BASE_SLOTS = createBaseSlots();

    private KeyboardLayout() {
    }

    public static KeyboardViewModel build(KeyboardLayoutId layoutId, List<SerializedKey> customKeys) {
        List<VisualKey> keys = new ArrayList<>();
        Set<SerializedKey> representedKeys = new LinkedHashSet<>();

        for (SlotDefinition slot : BASE_SLOTS) {
            ResolvedKey resolved = resolve(layoutId, slot);
            keys.add(new VisualKey(
                slot.id(),
                slot.sectionId(),
                resolved.key(),
                resolved.label(),
                slot.xUnits(),
                slot.yUnits(),
                slot.widthUnits(),
                1.0F,
                false
            ));
            representedKeys.add(resolved.key());
        }

        float customY = 12.0F;
        float customX = 0.0F;
        for (int index = 0; index < customKeys.size(); index++) {
            SerializedKey key = customKeys.get(index);
            float width = 1.4F;
            if (customX + width > HARDWARE_WIDTH) {
                customX = 0.0F;
                customY += 1.2F;
            }

            keys.add(new VisualKey(
                "custom-" + index,
                SECTION_CUSTOM,
                key,
                key.displayLabel(),
                customX,
                customY,
                width,
                1.0F,
                true
            ));
            representedKeys.add(key);
            customX += width + 0.2F;
        }

        // Center each extra row independently; a short final row must not pull the keyboard sideways.
        for (float rowY = 12.0F; rowY <= customY; rowY += 1.2F) {
            final float y = rowY;
            float rowWidth = (float) keys.stream().filter(key -> key.custom() && Math.abs(key.yUnits() - y) < 0.01F)
                .mapToDouble(key -> key.xUnits() + key.widthUnits()).max().orElse(0);
            for (int i = 0; i < keys.size(); i++) {
                var key = keys.get(i);
                if (key.custom() && Math.abs(key.yUnits() - y) < 0.01F) {
                    keys.set(i, new VisualKey(key.id(), key.sectionId(), key.key(), key.label(),
                        key.xUnits() + (HARDWARE_WIDTH - rowWidth) / 2, key.yUnits(), key.widthUnits(), key.heightUnits(), true));
                }
            }
        }
        List<VisualSection> sections = createSections(keys);
        return new KeyboardViewModel(List.copyOf(sections), List.copyOf(keys), Set.copyOf(representedKeys),
            KeyboardGeometry.bounds(sections));
    }

    private static ResolvedKey resolve(KeyboardLayoutId layoutId, SlotDefinition slot) {
        KeyboardLayoutSpec.LayoutKey resolved = KeyboardLayoutSpec.resolve(
            layoutId,
            slot.id(),
            slot.defaultKey().asConfigString(),
            slot.defaultLabel()
        );
        return new ResolvedKey(SerializedKey.parse(resolved.serializedKey()), resolved.label());
    }

    private static List<SlotDefinition> createBaseSlots() {
        List<SlotDefinition> slots = new ArrayList<>();

        addRow(slots, SECTION_F13, (HARDWARE_WIDTH - 14.2F) / 2, 0.0F, new Object[][] {
            {"f13", InputConstants.getKey("key.keyboard.f13").getValue(), "F13", 1.0F},
            {"f14", InputConstants.getKey("key.keyboard.f14").getValue(), "F14", 1.0F},
            {"f15", InputConstants.getKey("key.keyboard.f15").getValue(), "F15", 1.0F},
            {"f16", InputConstants.getKey("key.keyboard.f16").getValue(), "F16", 1.0F},
            {"f17", InputConstants.getKey("key.keyboard.f17").getValue(), "F17", 1.0F},
            {"f18", InputConstants.getKey("key.keyboard.f18").getValue(), "F18", 1.0F},
            {"f19", InputConstants.getKey("key.keyboard.f19").getValue(), "F19", 1.0F},
            {"f20", InputConstants.getKey("key.keyboard.f20").getValue(), "F20", 1.0F},
            {"f21", InputConstants.getKey("key.keyboard.f21").getValue(), "F21", 1.0F},
            {"f22", InputConstants.getKey("key.keyboard.f22").getValue(), "F22", 1.0F},
            {"f23", InputConstants.getKey("key.keyboard.f23").getValue(), "F23", 1.0F},
            {"f24", InputConstants.getKey("key.keyboard.f24").getValue(), "F24", 1.0F},

        });

        addRow(slots, SECTION_FUNCTIONS, 0.0F, 1.8F, new Object[][] {
            {"escape", InputConstants.getKey("key.keyboard.escape").getValue(), "Esc", 1.0F}
        });
        addRow(slots, SECTION_FUNCTIONS, 2.6F, 1.8F, new Object[][] {
            {"f1", InputConstants.getKey("key.keyboard.f1").getValue(), "F1", 1.0F},
            {"f2", InputConstants.getKey("key.keyboard.f2").getValue(), "F2", 1.0F},
            {"f3", InputConstants.getKey("key.keyboard.f3").getValue(), "F3", 1.0F},
            {"f4", InputConstants.getKey("key.keyboard.f4").getValue(), "F4", 1.0F}
        });
        addRow(slots, SECTION_FUNCTIONS, 7.6F, 1.8F, new Object[][] {
            {"f5", InputConstants.getKey("key.keyboard.f5").getValue(), "F5", 1.0F},
            {"f6", InputConstants.getKey("key.keyboard.f6").getValue(), "F6", 1.0F},
            {"f7", InputConstants.getKey("key.keyboard.f7").getValue(), "F7", 1.0F},
            {"f8", InputConstants.getKey("key.keyboard.f8").getValue(), "F8", 1.0F}
        });
        addRow(slots, SECTION_FUNCTIONS, 12.6F, 1.8F, new Object[][] {
            {"f9", InputConstants.getKey("key.keyboard.f9").getValue(), "F9", 1.0F},
            {"f10", InputConstants.getKey("key.keyboard.f10").getValue(), "F10", 1.0F},
            {"f11", InputConstants.getKey("key.keyboard.f11").getValue(), "F11", 1.0F},
            {"f12", InputConstants.getKey("key.keyboard.f12").getValue(), "F12", 1.0F}
        });
        addRow(slots, SECTION_SYSTEM, NAV_X, 1.8F, new Object[][] {
            {"printscreen", InputConstants.getKey("key.keyboard.print.screen").getValue(), "PrtSc", 1.0F},
            {"scrolllock", InputConstants.getKey("key.keyboard.scroll.lock").getValue(), "ScrLk", 1.0F},
            {"pause", InputConstants.getKey("key.keyboard.pause").getValue(), "Pause", 1.0F}
        });

        addRow(slots, SECTION_MAIN, 0.0F, 3.6F, new Object[][] {
            {"grave", InputConstants.getKey("key.keyboard.grave.accent").getValue(), "`", 1.0F},
            {"digit1", InputConstants.getKey("key.keyboard.1").getValue(), "1", 1.0F},
            {"digit2", InputConstants.getKey("key.keyboard.2").getValue(), "2", 1.0F},
            {"digit3", InputConstants.getKey("key.keyboard.3").getValue(), "3", 1.0F},
            {"digit4", InputConstants.getKey("key.keyboard.4").getValue(), "4", 1.0F},
            {"digit5", InputConstants.getKey("key.keyboard.5").getValue(), "5", 1.0F},
            {"digit6", InputConstants.getKey("key.keyboard.6").getValue(), "6", 1.0F},
            {"digit7", InputConstants.getKey("key.keyboard.7").getValue(), "7", 1.0F},
            {"digit8", InputConstants.getKey("key.keyboard.8").getValue(), "8", 1.0F},
            {"digit9", InputConstants.getKey("key.keyboard.9").getValue(), "9", 1.0F},
            {"digit0", InputConstants.getKey("key.keyboard.0").getValue(), "0", 1.0F},
            {"minus", InputConstants.getKey("key.keyboard.minus").getValue(), "-", 1.0F},
            {"equals", InputConstants.getKey("key.keyboard.equal").getValue(), "=", 1.0F},
            {"backspace", InputConstants.getKey("key.keyboard.backspace").getValue(), "Back", 2.2F}
        });
        addRow(slots, SECTION_NAVIGATION, NAV_X, 3.6F, new Object[][] {
            {"insert", InputConstants.getKey("key.keyboard.insert").getValue(), "Ins", 1.0F},
            {"home", InputConstants.getKey("key.keyboard.home").getValue(), "Home", 1.0F},
            {"pageup", InputConstants.getKey("key.keyboard.page.up").getValue(), "PgUp", 1.0F}
        });
        addRow(slots, SECTION_NUMPAD, NUMPAD_X, 3.6F, new Object[][] {
            {"numlock", InputConstants.getKey("key.keyboard.num.lock").getValue(), "Num", 1.0F},
            {"kpdivide", InputConstants.getKey("key.keyboard.keypad.divide").getValue(), "K/", 1.0F},
            {"kpmultiply", InputConstants.getKey("key.keyboard.keypad.multiply").getValue(), "K*", 1.0F},
            {"kpsubtract", InputConstants.getKey("key.keyboard.keypad.subtract").getValue(), "K-", 1.0F}
        });

        addRow(slots, SECTION_MAIN, 0.0F, 4.8F, new Object[][] {
            {"tab", InputConstants.getKey("key.keyboard.tab").getValue(), "Tab", 1.5F},
            {"q", InputConstants.getKey("key.keyboard.q").getValue(), "Q", 1.0F},
            {"w", InputConstants.getKey("key.keyboard.w").getValue(), "W", 1.0F},
            {"e", InputConstants.getKey("key.keyboard.e").getValue(), "E", 1.0F},
            {"r", InputConstants.getKey("key.keyboard.r").getValue(), "R", 1.0F},
            {"t", InputConstants.getKey("key.keyboard.t").getValue(), "T", 1.0F},
            {"y", InputConstants.getKey("key.keyboard.y").getValue(), "Y", 1.0F},
            {"u", InputConstants.getKey("key.keyboard.u").getValue(), "U", 1.0F},
            {"i", InputConstants.getKey("key.keyboard.i").getValue(), "I", 1.0F},
            {"o", InputConstants.getKey("key.keyboard.o").getValue(), "O", 1.0F},
            {"p", InputConstants.getKey("key.keyboard.p").getValue(), "P", 1.0F},
            {"leftbracket", InputConstants.getKey("key.keyboard.left.bracket").getValue(), "[", 1.0F},
            {"rightbracket", InputConstants.getKey("key.keyboard.right.bracket").getValue(), "]", 1.0F},
            {"backslash", InputConstants.getKey("key.keyboard.backslash").getValue(), "\\", 1.7F}
        });
        addRow(slots, SECTION_NAVIGATION, NAV_X, 4.8F, new Object[][] {
            {"delete", InputConstants.getKey("key.keyboard.delete").getValue(), "Del", 1.0F},
            {"end", InputConstants.getKey("key.keyboard.end").getValue(), "End", 1.0F},
            {"pagedown", InputConstants.getKey("key.keyboard.page.down").getValue(), "PgDn", 1.0F}
        });
        addRow(slots, SECTION_NUMPAD, NUMPAD_X, 4.8F, new Object[][] {
            {"kp7", InputConstants.getKey("key.keyboard.keypad.7").getValue(), "K7", 1.0F},
            {"kp8", InputConstants.getKey("key.keyboard.keypad.8").getValue(), "K8", 1.0F},
            {"kp9", InputConstants.getKey("key.keyboard.keypad.9").getValue(), "K9", 1.0F},
            {"kpadd", InputConstants.getKey("key.keyboard.keypad.add").getValue(), "K+", 1.0F}
        });

        addRow(slots, SECTION_MAIN, 0.0F, 6.0F, new Object[][] {
            {"capslock", InputConstants.getKey("key.keyboard.caps.lock").getValue(), "Caps", 1.8F},
            {"a", InputConstants.getKey("key.keyboard.a").getValue(), "A", 1.0F},
            {"s", InputConstants.getKey("key.keyboard.s").getValue(), "S", 1.0F},
            {"d", InputConstants.getKey("key.keyboard.d").getValue(), "D", 1.0F},
            {"f", InputConstants.getKey("key.keyboard.f").getValue(), "F", 1.0F},
            {"g", InputConstants.getKey("key.keyboard.g").getValue(), "G", 1.0F},
            {"h", InputConstants.getKey("key.keyboard.h").getValue(), "H", 1.0F},
            {"j", InputConstants.getKey("key.keyboard.j").getValue(), "J", 1.0F},
            {"k", InputConstants.getKey("key.keyboard.k").getValue(), "K", 1.0F},
            {"l", InputConstants.getKey("key.keyboard.l").getValue(), "L", 1.0F},
            {"semicolon", InputConstants.getKey("key.keyboard.semicolon").getValue(), ";", 1.0F},
            {"apostrophe", InputConstants.getKey("key.keyboard.apostrophe").getValue(), "'", 1.0F},
            {"enter", InputConstants.getKey("key.keyboard.enter").getValue(), "Enter", 2.6F}
        });
        addRow(slots, SECTION_NUMPAD, NUMPAD_X, 6.0F, new Object[][] {
            {"kp4", InputConstants.getKey("key.keyboard.keypad.4").getValue(), "K4", 1.0F},
            {"kp5", InputConstants.getKey("key.keyboard.keypad.5").getValue(), "K5", 1.0F},
            {"kp6", InputConstants.getKey("key.keyboard.keypad.6").getValue(), "K6", 1.0F},
            {"kpequal", InputConstants.getKey("key.keyboard.keypad.equal").getValue(), "K=", 1.0F}
        });

        addRow(slots, SECTION_MAIN, 0.0F, 7.2F, new Object[][] {
            {"leftshift", InputConstants.getKey("key.keyboard.left.shift").getValue(), "LShift", 2.2F},
            {"world1", InputConstants.getKey("key.keyboard.world.1").getValue(), "W1", 1.0F},
            {"z", InputConstants.getKey("key.keyboard.z").getValue(), "Z", 1.0F},
            {"x", InputConstants.getKey("key.keyboard.x").getValue(), "X", 1.0F},
            {"c", InputConstants.getKey("key.keyboard.c").getValue(), "C", 1.0F},
            {"v", InputConstants.getKey("key.keyboard.v").getValue(), "V", 1.0F},
            {"b", InputConstants.getKey("key.keyboard.b").getValue(), "B", 1.0F},
            {"n", InputConstants.getKey("key.keyboard.n").getValue(), "N", 1.0F},
            {"m", InputConstants.getKey("key.keyboard.m").getValue(), "M", 1.0F},
            {"comma", InputConstants.getKey("key.keyboard.comma").getValue(), ",", 1.0F},
            {"period", InputConstants.getKey("key.keyboard.period").getValue(), ".", 1.0F},
            {"slash", InputConstants.getKey("key.keyboard.slash").getValue(), "/", 1.0F},
            {"rightshift", InputConstants.getKey("key.keyboard.right.shift").getValue(), "RShift", 2.2F}
        });
        addRow(slots, SECTION_ARROWS, NAV_X + 1.2F, 7.2F, new Object[][] {
            {"up", InputConstants.getKey("key.keyboard.up").getValue(), "Up", 1.0F}
        });
        addRow(slots, SECTION_NUMPAD, NUMPAD_X, 7.2F, new Object[][] {
            {"kp1", InputConstants.getKey("key.keyboard.keypad.1").getValue(), "K1", 1.0F},
            {"kp2", InputConstants.getKey("key.keyboard.keypad.2").getValue(), "K2", 1.0F},
            {"kp3", InputConstants.getKey("key.keyboard.keypad.3").getValue(), "K3", 1.0F},
            {"kpenter", InputConstants.getKey("key.keyboard.keypad.enter").getValue(), "KEnt", 1.0F}
        });

        addRow(slots, SECTION_MAIN, 0.0F, 8.4F, new Object[][] {
            {"leftcontrol", InputConstants.getKey("key.keyboard.left.control").getValue(), "LCtrl", 1.4F},
            {"leftsuper", InputConstants.getKey("key.keyboard.left.win").getValue(), "LSuper", 1.2F},
            {"leftalt", InputConstants.getKey("key.keyboard.left.alt").getValue(), "LAlt", 1.2F},
            {"space", InputConstants.getKey("key.keyboard.space").getValue(), "Space", 5.9F},
            {"rightalt", InputConstants.getKey("key.keyboard.right.alt").getValue(), "RAlt", 1.2F},
            {"world2", InputConstants.getKey("key.keyboard.world.2").getValue(), "W2", 1.0F},
            {"rightsuper", InputConstants.getKey("key.keyboard.right.win").getValue(), "RSuper", 1.2F},
            {"menu", InputConstants.getKey("key.keyboard.application").getValue(), "Menu", 1.2F},
            {"rightcontrol", InputConstants.getKey("key.keyboard.right.control").getValue(), "RCtrl", 1.4F}
        });
        addRow(slots, SECTION_ARROWS, NAV_X, 8.4F, new Object[][] {
            {"left", InputConstants.getKey("key.keyboard.left").getValue(), "Left", 1.0F},
            {"down", InputConstants.getKey("key.keyboard.down").getValue(), "Down", 1.0F},
            {"right", InputConstants.getKey("key.keyboard.right").getValue(), "Right", 1.0F}
        });
        addRow(slots, SECTION_NUMPAD, NUMPAD_X, 8.4F, new Object[][] {
            {"kp0", InputConstants.getKey("key.keyboard.keypad.0").getValue(), "K0", 2.2F},
            {"kpdecimal", InputConstants.getKey("key.keyboard.keypad.period").getValue(), "K.", 1.0F}
        });

        Object[][] mouseButtons = {
            {"mouse-left", InputConstants.MOUSE_BUTTON_LEFT, "Left Click", 2.4F},
            {"mouse-right", InputConstants.MOUSE_BUTTON_RIGHT, "Right Click", 2.4F},
            {"mouse-middle", InputConstants.MOUSE_BUTTON_MIDDLE, "Middle Click", 2.4F},
            {"mouse-x1", InputConstants.MOUSE_BUTTON_4, "Side 1", 1.8F},
            {"mouse-x2", InputConstants.MOUSE_BUTTON_5, "Side 2", 1.8F}
        };
        float keyboardWidth = 0.0F;
        for (SlotDefinition slot : slots) {
            keyboardWidth = Math.max(keyboardWidth, slot.xUnits() + slot.widthUnits());
        }
        float mouseWidth = 0.2F * (mouseButtons.length - 1);
        for (Object[] button : mouseButtons) {
            mouseWidth += (float) button[3];
        }
        addRow(slots, SECTION_MOUSE, (keyboardWidth - mouseWidth) / 2.0F, 10.2F, mouseButtons);

        return List.copyOf(slots);
    }

    private static List<VisualSection> createSections(List<VisualKey> keys) {
        Map<String, SectionBounds> boundsBySection = new LinkedHashMap<>();
        for (VisualKey key : keys) {
            boundsBySection.computeIfAbsent(key.sectionId(), unused -> new SectionBounds())
                .include(key.xUnits(), key.yUnits(), key.widthUnits(), key.heightUnits());
        }

        List<VisualSection> sections = new ArrayList<>();
        for (Map.Entry<String, SectionBounds> entry : boundsBySection.entrySet()) {
            SectionBounds bounds = entry.getValue();
            if (entry.getKey().equals(SECTION_FUNCTIONS)) bounds.include(0, 1.8F, MAIN_WIDTH, 1);
            sections.add(new VisualSection(
                entry.getKey(),
                bounds.minX - 0.2F,
                bounds.minY - 0.2F,
                bounds.width() + 0.4F,
                bounds.height() + 0.4F
            ));
        }
        return sections;
    }

    private static void addRow(List<SlotDefinition> slots, String sectionId, float startX, float y, Object[][] row) {
        float x = startX;
        for (int index = 0; index < row.length; index++) {
            Object[] key = row[index];
            String slotId = (String) key[0];
            int value = (int) key[1];
            String label = (String) key[2];
            float width = sectionId.equals(SECTION_MAIN) && index == row.length - 1
                ? MAIN_WIDTH - x : (float) key[3];
            InputConstants.Type type = sectionId.equals(SECTION_MOUSE) ? InputConstants.Type.MOUSE : InputConstants.Type.KEYBOARD;
            int keyValue = value;
            slots.add(new SlotDefinition(slotId, sectionId, new SerializedKey(type, keyValue), label, x, y, width));
            x += width + 0.2F;
        }
    }

    private record SlotDefinition(
        String id,
        String sectionId,
        SerializedKey defaultKey,
        String defaultLabel,
        float xUnits,
        float yUnits,
        float widthUnits
    ) {
    }

    private record ResolvedKey(SerializedKey key, String label) {
    }

    private static final class SectionBounds {
        private float minX = Float.MAX_VALUE;
        private float minY = Float.MAX_VALUE;
        private float maxX = Float.MIN_VALUE;
        private float maxY = Float.MIN_VALUE;

        private void include(float x, float y, float width, float height) {
            this.minX = Math.min(this.minX, x);
            this.minY = Math.min(this.minY, y);
            this.maxX = Math.max(this.maxX, x + width);
            this.maxY = Math.max(this.maxY, y + height);
        }

        private float width() {
            return this.maxX - this.minX;
        }

        private float height() {
            return this.maxY - this.minY;
        }
    }
}
