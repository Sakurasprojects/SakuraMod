package dev.sakura.module;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sakura.SakuraMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public abstract class Module {
	public enum Category { COMBAT, RENDER, MOVEMENT, WORLD }

	/** Key code for "no default key"; the user can bind one in Controls. */
	public static final int UNBOUND = InputConstants.UNKNOWN.getValue();

	private final String name;
	private final String id;
	private final Category category;
	private final boolean hold;
	private final KeyMapping key;
	private final List<Setting<?>> settings = new ArrayList<>();
	private volatile boolean enabled;

	protected final Minecraft mc = Minecraft.getInstance();

	protected Module(String name, Category category, int defaultKey) {
		this(name, category, defaultKey, false);
	}

	/** @param hold true = active only while the key is held (no toggle, no chat message). */
	protected Module(String name, Category category, int defaultKey, boolean hold) {
		this.name = name;
		this.id = name.toLowerCase(Locale.ROOT);
		this.category = category;
		this.hold = hold;
		this.key = new KeyMapping("key.sakuramod." + id, InputConstants.Type.KEYBOARD, defaultKey, SakuraMod.KEY_CATEGORY);
	}

	protected <T> Setting<T> setting(Setting<T> s) {
		settings.add(s);
		return s;
	}

	public String name() { return name; }
	public String id() { return id; }
	public Category category() { return category; }
	public boolean isHold() { return hold; }
	public KeyMapping key() { return key; }
	public List<Setting<?>> settings() { return settings; }
	public boolean isEnabled() { return enabled; }

	public void toggle() { setEnabled(!enabled); }

	public void setEnabled(boolean value) {
		if (value == enabled) return;
		enabled = value;
		if (value) onEnable(); else onDisable();
		if (!hold && mc.player != null) {
			mc.player.sendSystemMessage(Component.literal("§d[Sakura]§r " + name + (value ? " §aON" : " §cOFF")));
		}
	}

	protected void onEnable() {}
	protected void onDisable() {}

	/** Visual-only modules that stay on across world changes and remember their on/off state. */
	public boolean isPersistent() { return false; }

	/** For persistent modules: on/off state when nothing is saved yet. */
	public boolean defaultOn() { return false; }

	/** Called by the menu after one of this module's settings changes. */
	public void onSettingChanged() {}

	/** Called at the end of every client tick while enabled and a level + player exist. */
	public void onTick() {}

	/** Extra HUD text next to the module name, or null. */
	public String hudInfo() { return null; }
}
