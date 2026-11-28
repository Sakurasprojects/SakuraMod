package dev.sakura.module.impl;

import dev.sakura.SakuraMod;
import dev.sakura.module.Module;
import dev.sakura.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Replaces the overworld and End sky with a skybox. Built-in skies: Sakura, Night, Sunset, Void.
 * Custom skies: make a folder in config/sakuramod/skyboxes/ (the folder name shows up in the
 * menu after a restart) with six square PNGs of the same size:
 * front, back, left, right, top, bottom (or north, south, west, east, up, down).
 * Front = north. The Nether has no sky, so nothing changes there. Drawing: see SkyRendererMixin.
 */
public final class Skybox extends Module {
	public static final List<String> BUILT_IN = List.of("Sakura", "Night", "Sunset", "Void");
	public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("sakuramod").resolve("skyboxes");

	private static volatile boolean active;
	private static volatile String selected = "Sakura";
	/** Bumped whenever the chosen sky changes, so the render thread reloads the texture. */
	private static volatile int version;

	private final Setting<String> sky = setting(new Setting<>("Sky", skyNames(), "Sakura"));

	public Skybox() {
		super("Skybox", Category.RENDER, UNBOUND);
	}

	@Override
	public boolean isPersistent() { return true; } // cosmetic: survives world changes, remembered between launches

	@Override
	protected void onEnable() {
		selected = sky.get();
		version++;
		active = true;
	}

	@Override
	protected void onDisable() { active = false; }

	@Override
	public void onSettingChanged() {
		selected = sky.get();
		version++;
	}

	public static boolean active() { return active; }
	public static String selected() { return selected; }
	public static int version() { return version; }

	/** Built-in names plus every sub-folder of config/sakuramod/skyboxes. Creates the folder and a help file. */
	private static List<String> skyNames() {
		List<String> names = new ArrayList<>(BUILT_IN);
		try {
			Files.createDirectories(DIR);
			Path help = DIR.resolve("README.txt");
			if (!Files.exists(help)) {
				Files.writeString(help, """
						SakuraMod custom skyboxes
						-------------------------
						1. Make a folder here, for example: my_sky
						2. Put six square PNG images of the same size in it, named:
						   front.png back.png left.png right.png top.png bottom.png
						   (north/south/west/east/up/down.png also work; front = north)
						3. Restart Minecraft, open the menu (Right Shift), Render > Skybox > right-click,
						   and pick your folder name in "Sky".
						""", StandardCharsets.UTF_8);
			}
			List<String> custom = new ArrayList<>();
			try (DirectoryStream<Path> ds = Files.newDirectoryStream(DIR, Files::isDirectory)) {
				for (Path p : ds) custom.add(p.getFileName().toString());
			}
			custom.sort(String.CASE_INSENSITIVE_ORDER);
			names.addAll(custom);
		} catch (IOException e) {
			SakuraMod.LOG.warn("Skybox folder {} not usable: {}", DIR, e.toString());
		}
		return names;
	}

	@Override
	public String hudInfo() { return sky.get(); }
}
