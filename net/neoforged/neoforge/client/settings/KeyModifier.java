package net.neoforged.neoforge.client.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.InputQuirks;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public enum KeyModifier {
   CONTROL {
      private static final Key[] KEYS = new Key[]{Type.KEYBOARD.getOrCreate(224), Type.KEYBOARD.getOrCreate(228)};

      @Override
      public boolean matches(Key key) {
         int keyCode = key.getValue();
         return keyCode == 224 || keyCode == 228;
      }

      @Override
      public boolean isActive(@Nullable IKeyConflictContext conflictContext) {
         return Minecraft.getInstance().hasControlDown();
      }

      @Override
      public Component getCombinedName(Key key, Supplier<Component> defaultLogic) {
         return Component.translatable("neoforge.controlsgui.control", new Object[]{defaultLogic.get()});
      }

      @Override
      public Key[] codes() {
         return KEYS;
      }
   },
   CONTROL_OR_COMMAND {
      private static final Key[] COMMAND_KEYS = new Key[]{Type.KEYBOARD.getOrCreate(227), Type.KEYBOARD.getOrCreate(231)};

      @Override
      public boolean matches(Key key) {
         if (!InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY) {
            return CONTROL.matches(key);
         } else {
            int keyCode = key.getValue();
            return keyCode == 227 || keyCode == 231;
         }
      }

      @Override
      public boolean isActive(@Nullable IKeyConflictContext conflictContext) {
         return !InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY ? CONTROL.isActive(conflictContext) : InputConstants.isKeyDown(227) || InputConstants.isKeyDown(231);
      }

      @Override
      public Component getCombinedName(Key key, Supplier<Component> defaultLogic) {
         return (Component)(InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY
            ? Component.translatable("neoforge.controlsgui.control.mac", new Object[]{defaultLogic.get()})
            : CONTROL.getCombinedName(key, defaultLogic));
      }

      @Override
      public Key[] codes() {
         return InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY ? COMMAND_KEYS : CONTROL.codes();
      }
   },
   SHIFT {
      private static final Key[] KEYS = new Key[]{Type.KEYBOARD.getOrCreate(225), Type.KEYBOARD.getOrCreate(229)};

      @Override
      public boolean matches(Key key) {
         return key.getValue() == 225 || key.getValue() == 229;
      }

      @Override
      public boolean isActive(@Nullable IKeyConflictContext conflictContext) {
         return Minecraft.getInstance().hasShiftDown();
      }

      @Override
      public Component getCombinedName(Key key, Supplier<Component> defaultLogic) {
         return Component.translatable("neoforge.controlsgui.shift", new Object[]{defaultLogic.get()});
      }

      @Override
      public Key[] codes() {
         return KEYS;
      }
   },
   ALT {
      private static final Key[] KEYS = new Key[]{Type.KEYBOARD.getOrCreate(226), Type.KEYBOARD.getOrCreate(230)};

      @Override
      public boolean matches(Key key) {
         return key.getValue() == 226 || key.getValue() == 230;
      }

      @Override
      public boolean isActive(@Nullable IKeyConflictContext conflictContext) {
         return Minecraft.getInstance().hasAltDown();
      }

      @Override
      public Component getCombinedName(Key keyCode, Supplier<Component> defaultLogic) {
         return Component.translatable("neoforge.controlsgui.alt", new Object[]{defaultLogic.get()});
      }

      @Override
      public Key[] codes() {
         return KEYS;
      }
   },
   NONE {
      private static final Key[] KEYS = new Key[0];

      @Override
      public boolean matches(Key key) {
         return false;
      }

      @Override
      public boolean isActive(@Nullable IKeyConflictContext conflictContext) {
         if (conflictContext != null && !conflictContext.conflicts(KeyConflictContext.IN_GAME)) {
            for (KeyModifier keyModifier : MODIFIER_VALUES) {
               if (keyModifier.isActive(conflictContext)) {
                  return false;
               }
            }
         }

         return true;
      }

      @Override
      public Component getCombinedName(Key key, Supplier<Component> defaultLogic) {
         return defaultLogic.get();
      }

      @Override
      public Key[] codes() {
         return KEYS;
      }
   };

   public static final KeyModifier[] MODIFIER_VALUES = InputQuirks.ON_OSX
      ? new KeyModifier[]{SHIFT, CONTROL_OR_COMMAND, CONTROL, ALT}
      : new KeyModifier[]{SHIFT, CONTROL, ALT};

   public static List<KeyModifier> getActiveModifiers() {
      List<KeyModifier> modifiers = new ArrayList<>();

      for (KeyModifier keyModifier : MODIFIER_VALUES) {
         if (keyModifier.isActive(null)) {
            modifiers.add(keyModifier);
         }
      }

      return modifiers;
   }

   public static KeyModifier getKeyModifier(Key key) {
      for (KeyModifier keyModifier : MODIFIER_VALUES) {
         if (keyModifier.matches(key)) {
            return keyModifier;
         }
      }

      return NONE;
   }

   public static boolean isKeyCodeModifier(Key key) {
      return getKeyModifier(key) != NONE;
   }

   public static KeyModifier valueFromString(String stringValue) {
      try {
         return valueOf(stringValue);
      } catch (IllegalArgumentException | NullPointerException var2) {
         return NONE;
      }
   }

   public abstract boolean matches(Key var1);

   public abstract boolean isActive(@Nullable IKeyConflictContext var1);

   public abstract Component getCombinedName(Key var1, Supplier<Component> var2);

   public abstract Key[] codes();
}
