package dev.sakura.module;

import dev.sakura.module.impl.AdvBaseFinder;
import dev.sakura.module.impl.AutoArmor;
import dev.sakura.module.impl.AutoPilot;
import dev.sakura.module.impl.BlockSearch;
import dev.sakura.module.impl.CustomFOV;
import dev.sakura.module.impl.Skybox;
import dev.sakura.module.impl.NewChunks;
import dev.sakura.module.impl.PlayerLog;
import dev.sakura.module.impl.SignFinder;
import dev.sakura.module.impl.AutoClicker;
import dev.sakura.module.impl.AutoDig;
import dev.sakura.module.impl.AutoFarm;
import dev.sakura.module.impl.Nuker;
import dev.sakura.module.impl.AutoEat;
import dev.sakura.module.impl.AutoRespawn;
import dev.sakura.module.impl.AutoTool;
import dev.sakura.module.impl.AutoTotem;
import dev.sakura.module.impl.BaseFinder;
import dev.sakura.module.impl.ChestESP;
import dev.sakura.module.impl.ESP;
import dev.sakura.module.impl.ElytraFly;
import dev.sakura.module.impl.FastPlace;
import dev.sakura.module.impl.Flight;
import dev.sakura.module.impl.Fullbright;
import dev.sakura.module.impl.Hud;
import dev.sakura.module.impl.InventoryMove;
import dev.sakura.module.impl.KillAura;
import dev.sakura.module.impl.Nametags;
import dev.sakura.module.impl.NoFall;
import dev.sakura.module.impl.Scaffold;
import dev.sakura.module.impl.Speed;
import dev.sakura.module.impl.Sprint;
import dev.sakura.module.impl.Step;
import dev.sakura.module.impl.Tracers;
import dev.sakura.module.impl.TriggerBot;
import dev.sakura.module.impl.Velocity;
import dev.sakura.module.impl.XRay;
import dev.sakura.module.impl.Zoom;

import java.util.List;

public final class ModuleManager {
	// Combat
	public static final KillAura KILL_AURA = new KillAura();
	public static final TriggerBot TRIGGER_BOT = new TriggerBot();
	public static final AutoClicker AUTO_CLICKER = new AutoClicker();
	public static final AutoTotem AUTO_TOTEM = new AutoTotem();
	public static final AutoArmor AUTO_ARMOR = new AutoArmor();
	public static final AutoEat AUTO_EAT = new AutoEat();
	public static final Velocity VELOCITY = new Velocity();
	// Render
	public static final XRay XRAY = new XRay();
	public static final Fullbright FULLBRIGHT = new Fullbright();
	public static final ESP ESP = new ESP();
	public static final Tracers TRACERS = new Tracers();
	public static final ChestESP CHEST_ESP = new ChestESP();
	public static final Nametags NAMETAGS = new Nametags();
	public static final Zoom ZOOM = new Zoom();
	public static final BlockSearch BLOCK_SEARCH = new BlockSearch();
	public static final Skybox SKYBOX = new Skybox();
	public static final CustomFOV CUSTOM_FOV = new CustomFOV();
	public static final Hud HUD = new Hud();
	// Movement
	public static final Sprint SPRINT = new Sprint();
	public static final Speed SPEED = new Speed();
	public static final Flight FLIGHT = new Flight();
	public static final ElytraFly ELYTRA_FLY = new ElytraFly();
	public static final Step STEP = new Step();
	public static final NoFall NO_FALL = new NoFall();
	public static final InventoryMove INVENTORY_MOVE = new InventoryMove();
	public static final AutoPilot AUTO_PILOT = new AutoPilot();
	// World
	public static final BaseFinder BASE_FINDER = new BaseFinder();
	public static final AdvBaseFinder ADV_BASE_FINDER = new AdvBaseFinder();
	public static final NewChunks NEW_CHUNKS = new NewChunks();
	public static final SignFinder SIGN_FINDER = new SignFinder();
	public static final PlayerLog PLAYER_LOG = new PlayerLog();
	public static final Scaffold SCAFFOLD = new Scaffold();
	public static final Nuker NUKER = new Nuker();
	public static final AutoDig AUTO_DIG = new AutoDig();
	public static final AutoFarm AUTO_FARM = new AutoFarm();
	public static final FastPlace FAST_PLACE = new FastPlace();
	public static final AutoTool AUTO_TOOL = new AutoTool();
	public static final AutoRespawn AUTO_RESPAWN = new AutoRespawn();

	public static final List<Module> ALL = List.of(
			KILL_AURA, TRIGGER_BOT, AUTO_CLICKER, AUTO_TOTEM, AUTO_ARMOR, AUTO_EAT, VELOCITY,
			XRAY, FULLBRIGHT, ESP, TRACERS, CHEST_ESP, NAMETAGS, BLOCK_SEARCH, SKYBOX, CUSTOM_FOV, ZOOM, HUD,
			SPRINT, SPEED, FLIGHT, ELYTRA_FLY, STEP, NO_FALL, INVENTORY_MOVE, AUTO_PILOT,
			BASE_FINDER, ADV_BASE_FINDER, NEW_CHUNKS, SIGN_FINDER, PLAYER_LOG, SCAFFOLD, NUKER, AUTO_DIG, AUTO_FARM, FAST_PLACE, AUTO_TOOL, AUTO_RESPAWN);

	private ModuleManager() {}

	/** Turns off every non-persistent module. Runs on world change and disconnect so nothing keeps clicking or attacking. */
	public static void disableAll() {
		for (Module m : ALL) {
			if (!m.isPersistent()) m.setEnabled(false);
		}
	}
}
