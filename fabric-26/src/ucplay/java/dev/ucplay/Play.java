package dev.ucplay;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Test-only scripted player for scripts/client-play.txt. Runs one step at a time on the client thread. */
public final class Play implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("ucplay");

    private final List<String> steps = new ArrayList<>();
    private int next;
    private int waitTicks = -1;
    private String pending;
    private CompletableFuture<String> command;
    private int rejoin;
    private int rejoinTicks;
    private String world;
    private boolean started;
    private int settle;
    private BlockPos mining;
    private int miningTicks;
    private String[] find;
    private int findNext;
    private int findTicks;
    private Condition until;
    private int untilTicks;

    /** Null once true, else what is there instead. */
    private interface Condition {
        String why(Minecraft mc) throws Exception;
    }

    private void until(String[] a, int given, int normally, Condition condition) {
        until = condition;
        untilTicks = a.length > given ? Integer.parseInt(a[given]) : normally;
    }

    private static String id(ItemStack stack) {
        return stack.isEmpty() ? "empty" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    @Override
    public void onInitializeClient() {
        File file = new File("ucplay.txt").getAbsoluteFile();
        if (!file.isFile()) {
            return;
        }
        // Frame rate over the whole run, one line a second. A hitch is a long gap between two client ticks.
        long[] sample = new long[4]; // last tick, ticks this second, worst gap, worst frame
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long now = System.nanoTime();
            if (sample[0] != 0) sample[2] = Math.max(sample[2], now - sample[0]);
            sample[0] = now;
            sample[3] = Math.max(sample[3], client.getFrameTimeNs());
            if (++sample[1] >= 20) {
                Screen open = client.gui.screen();
                LOG.info("UCFPS fps={} worst_frame_ms={} worst_tick_gap_ms={} screen={}", client.getFps(), sample[3] / 1_000_000,
                        sample[2] / 1_000_000, open == null ? "none" : open.getClass().getSimpleName());
                sample[1] = sample[2] = sample[3] = 0;
            }
        });
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                line = line.strip();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    steps.add(line);
                }
            }
        } catch (Exception e) {
            LOG.error("UCPLAY cannot read {}", file, e);
            return;
        }
        LOG.info("UCPLAY {} steps from {}", steps.size(), file);
        try {
            // A command that throws says only that it did; at debug level the game also says why.
            Class.forName("org.apache.logging.log4j.core.config.Configurator")
                    .getMethod("setLevel", String.class, Class.forName("org.apache.logging.log4j.Level"))
                    .invoke(null, "net.minecraft.commands.Commands",
                            Class.forName("org.apache.logging.log4j.Level").getField("DEBUG").get(null));
        } catch (ReflectiveOperationException e) {
            LOG.warn("UCPLAY command errors stay hidden: {}", e.toString());
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private boolean kicked;
    private int kickedTicks;

    /** A disconnect screen that no step asked for: say what it says, photograph it and close the game. */
    private boolean disconnected(Minecraft mc) {
        if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen screen)) {
            return kicked;
        }
        kicked = true;
        if (++kickedTicks == 20) {
            for (var field : screen.getClass().getDeclaredFields()) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(screen);
                    if (value instanceof net.minecraft.network.DisconnectionDetails d) {
                        LOG.info("UCPLAY disconnected: {}", d.reason().getString());
                    }
                } catch (Exception e) {
                    LOG.warn("UCPLAY cannot read the disconnect screen", e);
                }
            }
            Screenshot.grab(mc.gameDirectory, "disconnected.png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> LOG.info("UCPLAY shot {}", message.getString()));
        }
        if (kickedTicks == 200) {
            mc.stop();
        }
        return true;
    }

    private void tick(Minecraft mc) {
        if (disconnected(mc)) {
            return;
        }
        if (!started) {
            if (mc.level == null || mc.player == null || mc.gui.overlay() != null || mc.gui.screen() != null) {
                return;
            }
            if (++settle < 100) {
                return;
            }
            started = true;
            world = mc.getSingleplayerServer() == null ? null
                    : mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                    .toAbsolutePath().normalize().getFileName().toString();
            LOG.info("UCPLAY in the world {}", world);
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        if (mining != null) {
            miningTicks++;
            boolean gone = mc.level.getBlockState(mining).isAir();
            if (!gone && miningTicks < 400) {
                mc.gameMode.continueDestroyBlock(mining, Direction.UP);
                return;
            }
            mc.gameMode.stopDestroyBlock();
            LOG.info("UCPLAY mined {} in {} ticks: {}", mining, miningTicks, gone);
            mining = null;
            done(gone ? "" : "the block is still there");
            return;
        }
        if (until != null) {
            String why;
            try {
                why = until.why(mc);
            } catch (Throwable e) {
                why = e.toString();
                LOG.error("UCPLAY {} {} threw", next, pending, e);
                untilTicks = 0;
            }
            if (why == null) {
                until = null;
                done("");
                waitTicks = 2;
            } else if (--untilTicks <= 0) {
                until = null;
                done(why);
            }
            return;
        }
        if (find != null) {
            if (++findTicks < 20) {
                return;
            }
            findTicks = 0;
            var menu = mc.player.containerMenu;
            int slot = Integer.parseInt(find[1]);
            ItemStack held = menu.slots.size() > slot ? menu.slots.get(slot).getItem() : ItemStack.EMPTY;
            if (BuiltInRegistries.ITEM.getKey(held.getItem()).toString().equals(find[2])) {
                LOG.info("UCPLAY found {} at {}", describe(held), findNext > 3 ? find[findNext - 1] : "start");
                find = null;
                done("");
            } else if (findNext >= find.length || mc.gui.screen() == null) {
                find = null;
                done("not found, the slot holds " + describe(held));
            } else {
                String[] xy = find[findNext++].split(",");
                MouseButtonEvent event = new MouseButtonEvent(Double.parseDouble(xy[0]), Double.parseDouble(xy[1]), new MouseButtonInfo(1, 0));
                mc.gui.screen().mouseClicked(event, false);
                mc.gui.screen().mouseReleased(event);
            }
            return;
        }
        if (command != null) {
            if (!command.isDone()) {
                return;
            }
            String problem = command.getNow("no result");
            command = null;
            done(problem);
            return;
        }
        if (rejoin > 0) {
            rejoining(mc);
            return;
        }
        if (next >= steps.size()) {
            if (pending == null && next == steps.size()) {
                LOG.info("UCPLAY DONE");
                next++;
            }
            return;
        }
        pending = steps.get(next++);
        try {
            String problem = run(mc, pending);
            if (problem == null) {
                if (command == null && rejoin == 0 && mining == null && find == null && until == null && pending != null) {
                    done("");
                }
            } else {
                done(problem);
            }
        } catch (Throwable e) {
            LOG.error("UCPLAY {} {} FAILED {}", next, pending, e.toString(), e);
            pending = null;
            command = null;
        }
    }

    private static String describe(ItemStack stack) {
        if (stack.isEmpty()) {
            return "nothing";
        }
        String name = BuiltInRegistries.ITEM.getKey(stack.getItem()) + " x" + stack.getCount();
        if (stack.getDamageValue() > 0) {
            name += " damage " + stack.getDamageValue();
        }
        return name;
    }

    private void done(String problem) {
        if (problem == null || problem.isEmpty()) {
            LOG.info("UCPLAY {} {} OK", next, pending);
        } else {
            LOG.warn("UCPLAY {} {} FAILED {}", next, pending, problem);
        }
        pending = null;
    }

    /** Null when the step worked or goes on by itself, else why not. */
    private String run(Minecraft mc, String step) throws Exception {
        String[] a = step.split("\\s+");
        String rest = step.substring(a[0].length()).strip();
        LocalPlayer player = mc.player;
        switch (a[0]) {
            case "wait" -> waitTicks = Integer.parseInt(a[1]);
            case "perf" -> {
                // Sample the live client while it keeps rendering and ticking normally.
                int count = Integer.parseInt(a[2]);
                if (count < 20 || count > 1200) return "expected 20..1200 ticks";
                int[] fps = new int[count];
                long[] frameNs = new long[count];
                int[] index = {0};
                until(a, 4, count + 20, client -> {
                    int i = index[0]++;
                    fps[i] = client.getFps();
                    frameNs[i] = client.getFrameTimeNs();
                    if (index[0] < count) return "sampled " + index[0] + " of " + count;
                    java.util.Arrays.sort(fps);
                    java.util.Arrays.sort(frameNs);
                    double p95Ms = frameNs[Math.min(count - 1, count * 95 / 100)] / 1_000_000.0;
                    LOG.info("UCPLAY PERF {} samples={} window_active={} fps_limit={} fps_min={} fps_p05={} fps_median={} frame_ms_p50={} frame_ms_p95={}",
                            a[1], count, client.isWindowActive(), client.options.framerateLimit().get(),
                            fps[0], fps[Math.min(count - 1, count / 20)], fps[count / 2],
                            frameNs[count / 2] / 1_000_000.0, p95Ms);
                    if (a.length > 3 && p95Ms > Double.parseDouble(a[3])) {
                        untilTicks = 1;
                        return "p95 frame time " + p95Ms + " ms exceeds " + a[3] + " ms";
                    }
                    return null;
                });
            }
            case "cmd" -> command(mc, rest);
            case "sneak" -> {
                if (a.length != 2 || !(a[1].equals("true") || a[1].equals("false"))) return "expected sneak true or false";
                boolean down = Boolean.parseBoolean(a[1]);
                mc.options.keyShift.setDown(down);
                // KeyboardInput reads the binding on the next game tick. Wait for the local player to observe it.
                until(a, 2, 40, m -> m.player.isShiftKeyDown() == down ? null : "sneak key did not change");
            }
            case "use" -> {
                BlockPos pos = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                Direction face = a.length > 4 ? Direction.valueOf(a[4].toUpperCase(java.util.Locale.ROOT)) : Direction.UP;
                Vec3 hit = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                look(player, hit);
                InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false));
                LOG.info("UCPLAY use result {}", result);
            }
            case "glueclick" -> {
                // Exercise Create's actual selection handler, which ordinary useItemOn does not invoke.
                BlockPos pos = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                Direction face = Direction.valueOf(a[4].toUpperCase(java.util.Locale.ROOT));
                Vec3 hit = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                look(player, hit);
                mc.hitResult = new BlockHitResult(hit, face, pos, false);
                Object handler = Class.forName("com.simibubi.create.CreateClient").getField("GLUE_HANDLER").get(null);
                handler.getClass().getMethod("tick").invoke(handler);
                boolean accepted = (boolean) handler.getClass().getMethod("onMouseInput", boolean.class).invoke(handler, false);
                if (!accepted) return "Create did not accept the Super Glue click";
            }
            case "bracketinfo" -> {
                BlockPos pos = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                var be = mc.level.getBlockEntity(pos);
                if (be == null) return "no client block entity at " + pos;
                Class<?> bracketClass = Class.forName("com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour");
                Class<?> behaviourClass = Class.forName("com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour");
                Class<?> typeClass = Class.forName("com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType");
                Object type = bracketClass.getField("TYPE").get(null);
                Object behaviour = behaviourClass.getMethod("get", net.minecraft.world.level.block.entity.BlockEntity.class, typeClass)
                        .invoke(null, be, type);
                Object bracket = behaviour == null ? null : bracketClass.getMethod("getBracket").invoke(behaviour);
                // The helper compiles against the game only, so the mod's own model swap is looked up by name.
                Object swapped = null;
                try {
                    swapped = Class.forName("dev.universalcraft.models.NeoModelSwap")
                            .getMethod("swapped", net.minecraft.world.level.block.state.BlockState.class)
                            .invoke(null, mc.level.getBlockState(pos));
                } catch (ReflectiveOperationException e) {
                    LOG.warn("UCPLAY BRACKET swap lookup failed", e);
                }
                LOG.info("UCPLAY BRACKET {} client={} swapped={}", pos, bracket,
                        swapped == null ? "none" : swapped.getClass().getName());
                if ("present".equals(a[4]) && bracket == null) return "client bracket state is absent";
                if ("absent".equals(a[4]) && bracket != null) return "client bracket state should be empty";
            }
            case "slot" -> player.getInventory().setSelectedSlot(Integer.parseInt(a[1]));
            case "inv" -> mc.gui.setScreen(new InventoryScreen(player));
            case "creative" -> {
                net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(player.connection.enabledFeatures(), true, player.level().registryAccess());
                CreativeModeTab tab = tab(a[1]);
                if (tab == null) {
                    return "no such tab";
                }
                CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(player, player.connection.enabledFeatures(), true);
                mc.gui.setScreen(screen);
                // Fabric API puts mods' tabs on further pages: its own method turns the page too.
                for (Method m : screen.getClass().getMethods()) {
                    if (m.getName().equals("setSelectedTab") && m.getParameterCount() == 1) {
                        m.invoke(screen, tab);
                        return null;
                    }
                }
                Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
                select.setAccessible(true);
                select.invoke(screen, tab);
            }
            case "gallery" -> {
                // gallery NAMESPACE PAGE: every item of a mod as the game draws it, to be looked at in a screenshot.
                List<ItemStack> items = new ArrayList<>();
                for (var item : BuiltInRegistries.ITEM) {
                    if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(a[1])) items.add(new ItemStack(item));
                }
                int page = Integer.parseInt(a[2]);
                mc.gui.setScreen(new Screen(Component.literal("gallery")) {
                    @Override
                    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g) {
                        g.fill(0, 0, width, height, 0xFF8B8B8B);
                        int columns = width / 24, perPage = columns * (height / 24);
                        for (int i = page * perPage; i < Math.min(items.size(), (page + 1) * perPage); i++) {
                            int at = i - page * perPage;
                            g.item(items.get(i), 4 + at % columns * 24, 4 + at / columns * 24);
                        }
                    }
                });
                LOG.info("UCPLAY gallery {} items {}", a[1], items.size());
            }
            case "blocks" -> {
                // blocks NAMESPACE X Y Z COLUMNS: places every block of a mod, two apart, and logs which is where.
                int x = Integer.parseInt(a[2]), y = Integer.parseInt(a[3]), z = Integer.parseInt(a[4]);
                int columns = Integer.parseInt(a[5]), i = 0;
                for (var block : BuiltInRegistries.BLOCK) {
                    Identifier id = BuiltInRegistries.BLOCK.getKey(block);
                    if (!id.getNamespace().equals(a[1])) continue;
                    int bx = x + i % columns * 2, bz = z + i / columns * 2;
                    command(mc, "setblock " + bx + " " + (y - 1) + " " + bz + " minecraft:smooth_stone");
                    command(mc, "setblock " + bx + " " + y + " " + bz + " " + id);
                    LOG.info("UCPLAY block {} at {} {} {} {}", i++, bx, y, bz, id);
                }
                LOG.info("UCPLAY blocks {} placed {}", a[1], i);
            }
            case "tabs" -> {
                int i = 0;
                for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                    LOG.info("UCPLAY tab {} {} items {}", i++, BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab), tab.getDisplayItems().size());
                }
            }
            case "badnames" -> {
                // Display empty items and items named by a raw translation key.
                net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(player.connection.enabledFeatures(), true, player.level().registryAccess());
                CreativeModeTab tab = tab(a[1]);
                if (tab == null) {
                    return "no such tab";
                }
                int i = 0;
                for (ItemStack stack : tab.getDisplayItems()) {
                    String name = stack.getHoverName().getString();
                    if (stack.isEmpty() || name.startsWith("item.") || name.startsWith("block.")) {
                        LOG.info("UCPLAY bad {} #{} {} name '{}' components {}", a[1], i,
                                BuiltInRegistries.ITEM.getKey(stack.getItem()), name, stack.getComponentsPatch());
                    }
                    i++;
                }
                LOG.info("UCPLAY badnames {} checked {}", a[1], i);
            }
            case "close" -> {
                Screen open = mc.gui.screen();
                if (open != null) {
                    open.onClose();
                }
            }
            case "screen" -> LOG.info("UCPLAY screen {}", mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName());
            case "screenis" -> {
                until(a, 2, 80, client -> {
                    var open = client.gui.screen();
                    String name = open == null ? "none" : open.getClass().getName();
                    return name.equals(a[1]) ? null : "the screen is " + name;
                });
            }
            case "shot" -> Screenshot.grab(mc.gameDirectory, a[1] + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> LOG.info("UCPLAY shot {}", message.getString()));
            case "rejoin" -> {
                if (world == null) return "no integrated world";
                rejoin = 1;
                rejoinTicks = 0;
                mc.disconnectFromWorld(Component.literal("ucplay"));
            }
            case "quit" -> {
                // Should stopping hang, say where every thread is.
                Thread watch = new Thread(() -> {
                    try {
                        Thread.sleep(30_000);
                    } catch (InterruptedException e) {
                        return;
                    }
                    Thread.getAllStackTraces().forEach((thread, stack) -> {
                        if (stack.length == 0) return;
                        StringBuilder text = new StringBuilder();
                        for (int i = 0; i < Math.min(stack.length, 30); i++) text.append("\n\tat ").append(stack[i]);
                        LOG.info("UCPLAY stuck thread {} {}{}", thread.getName(), thread.getState(), text);
                    });
                }, "ucplay-quit-watch");
                watch.setDaemon(true);
                watch.start();
                mc.stop();
            }
            case "slots" -> {
                var menu = player.containerMenu;
                LOG.info("UCPLAY menu {} {} slots, carried {}", menu.getClass().getName(), menu.slots.size(), describe(menu.getCarried()));
                for (int i = 0; i < menu.slots.size(); i++) {
                    var s = menu.slots.get(i);
                    if (!s.getItem().isEmpty()) {
                        LOG.info("UCPLAY slot {} {} at {},{} {}", i, s.getClass().getSimpleName(), s.x, s.y, describe(s.getItem()));
                    }
                }
            }
            case "click" -> {
                int slot = Integer.parseInt(a[1]);
                String how = a.length > 2 ? a[2] : "left";
                mc.gameMode.handleContainerInput(player.containerMenu.containerId, slot, how.equals("right") ? 1 : 0,
                        how.equals("shift") ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, player);
            }
            case "find" -> {
                // find SLOT ITEM X,Y ...: press those points one by one until that menu slot holds the item
                find = a;
                findNext = 3;
                findTicks = 0;
            }
            case "take" -> {
                // shift-click the first slot of the open menu, outside the player's inventory, that holds that item
                var menu = player.containerMenu;
                for (int i = 0; i < menu.slots.size(); i++) {
                    var s = menu.slots.get(i);
                    if (s.container != player.getInventory() && BuiltInRegistries.ITEM.getKey(s.getItem().getItem()).toString().equals(a[1])) {
                        mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, player);
                        return null;
                    }
                }
                return "no slot holds it";
            }
            case "clickitem" -> {
                // the first slot of the player's part of the menu holding that item: clickitem ID [left|right|shift]
                var menu = player.containerMenu;
                String how = a.length > 2 ? a[2] : "shift";
                for (int i = 0; i < menu.slots.size(); i++) {
                    var s = menu.slots.get(i);
                    if (s.container == player.getInventory() && BuiltInRegistries.ITEM.getKey(s.getItem().getItem()).toString().equals(a[1])) {
                        mc.gameMode.handleContainerInput(menu.containerId, i, how.equals("right") ? 1 : 0,
                                how.equals("shift") ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, player);
                        return null;
                    }
                }
                return "not in the inventory";
            }
            case "press" -> {
                // press X Y [right]: the mouse on the open screen, in gui pixels of the whole window
                Screen open = mc.gui.screen();
                if (open == null) {
                    return "no screen";
                }
                MouseButtonEvent event = new MouseButtonEvent(Double.parseDouble(a[1]), Double.parseDouble(a[2]),
                        new MouseButtonInfo(a.length > 3 ? 3 : 1, 0));
                boolean took = open.mouseClicked(event, false);
                open.mouseReleased(event);
                LOG.info("UCPLAY press taken {}", took);
            }
            case "mouse", "key" -> {
                // mouse left|right down|up, key NAME down|up (an InputConstants KEY_ name): the input as the window would
                // send it, for what mods read off their own keys. The test window has no focus, so it is told it grabbed.
                try {
                    var grabbed = mc.mouseHandler.getClass().getDeclaredField("mouseGrabbed");
                    grabbed.setAccessible(true);
                    grabbed.setBoolean(mc.mouseHandler, true);
                    var focused = mc.getWindow().getClass().getDeclaredField("focused");
                    focused.setAccessible(true);
                    focused.setBoolean(mc.getWindow(), true);
                    int action = InputConstants.class.getField(a[2].equals("down") ? "PRESS" : "RELEASE").getInt(null);
                    if (a[0].equals("mouse")) {
                        int button = InputConstants.class.getField("MOUSE_BUTTON_" + a[1].toUpperCase()).getInt(null);
                        mc.mouseHandler.onButton(mc.getWindow().handle(), new MouseButtonInfo(button, 0), action);
                    } else {
                        int code = InputConstants.class.getField("KEY_" + a[1].toUpperCase()).getInt(null);
                        mc.keyboardHandler.keyPress(mc.getWindow().handle(), action, new KeyEvent(code, 0, 0, false));
                    }
                } catch (ReflectiveOperationException e) {
                    return e.toString();
                }
                StringBuilder held = new StringBuilder();
                for (var mapping : mc.options.keyMappings) {
                    if (mapping.isDown()) held.append(' ').append(mapping.getName());
                }
                LOG.info("UCPLAY keys down:{} (window active {}, mouse grabbed {}, screen {})", held, mc.isWindowActive(),
                        mc.mouseHandler.isMouseGrabbed(), mc.gui.screen() != null);
            }
            case "profile" -> {
                // profile SECONDS: samples the render thread from another one and logs where it spends its time.
                Thread render = Thread.currentThread();
                long end = System.currentTimeMillis() + Integer.parseInt(a[1]) * 1000L;
                Thread sampler = new Thread(() -> {
                    java.util.Map<String, Integer> self = new java.util.HashMap<>(), inclusive = new java.util.HashMap<>();
                    int samples = 0;
                    try {
                        while (System.currentTimeMillis() < end) {
                            StackTraceElement[] stack = render.getStackTrace();
                            if (stack.length > 0) {
                                samples++;
                                self.merge(stack[0].getClassName() + "." + stack[0].getMethodName(), 1, Integer::sum);
                                java.util.Set<String> seen = new java.util.HashSet<>();
                                for (StackTraceElement e : stack) {
                                    String name = e.getClassName() + "." + e.getMethodName();
                                    if (seen.add(name)) inclusive.merge(name, 1, Integer::sum);
                                }
                            }
                            Thread.sleep(10);
                        }
                    } catch (InterruptedException e) {
                        return;
                    }
                    LOG.info("UCPLAY profile {} samples", samples);
                    for (var map : java.util.List.of(self, inclusive)) {
                        String kind = map == self ? "self" : "inclusive";
                        map.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(map == self ? 15 : 60)
                                .forEach(e -> LOG.info("UCPLAY profile {} {} {}", kind, e.getValue(), e.getKey()));
                    }
                }, "ucplay-profile");
                sampler.setDaemon(true);
                sampler.start();
            }
            case "mine" -> {
                mining = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                miningTicks = 0;
                look(player, Vec3.atCenterOf(mining));
                mc.gameMode.startDestroyBlock(mining, Direction.UP);
                return null;
            }
            case "inventory" -> {
                StringBuilder all = new StringBuilder();
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    var stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty()) {
                        all.append(i).append('=').append(describe(stack)).append("; ");
                    }
                }
                LOG.info("UCPLAY inventory {}", all);
            }
            case "block" -> {
                BlockPos pos = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                until(a, 5, 200, m -> {
                    var state = m.level.getBlockState(pos);
                    String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                    int open = a[4].indexOf('[');
                    boolean same = name.equals(open < 0 ? a[4] : a[4].substring(0, open));
                    if (same && open >= 0) {
                        String all = state.toString();
                        for (String wanted : a[4].substring(open + 1, a[4].length() - 1).split(",")) {
                            same &= all.contains(wanted + ",") || all.contains(wanted + "]");
                        }
                    }
                    return same ? null : "there is " + state;
                });
            }
            case "slotis" -> {
                int slot = Integer.parseInt(a[1]);
                int count = Integer.parseInt(a[3]);
                until(a, 4, 200, m -> {
                    var menu = m.player.containerMenu;
                    if (slot >= menu.slots.size()) {
                        return "the menu has " + menu.slots.size() + " slots";
                    }
                    ItemStack stack = menu.slots.get(slot).getItem();
                    return id(stack).equals(a[2]) && (stack.isEmpty() || stack.getCount() == count) ? null : "the slot holds " + describe(stack);
                });
            }
            case "has" -> {
                int count = Integer.parseInt(a[2]);
                until(a, 3, 200, m -> {
                    int n = 0;
                    for (int i = 0; i < m.player.getInventory().getContainerSize(); i++) {
                        ItemStack stack = m.player.getInventory().getItem(i);
                        if (id(stack).equals(a[1])) {
                            n += stack.getCount();
                        }
                    }
                    return n == count ? null : "the inventory holds " + n;
                });
            }
            default -> {
                return "unknown step";
            }
        }
        return null;
    }

    private void rejoining(Minecraft mc) {
        rejoinTicks++;
        if (rejoinTicks > 2400) {
            rejoin = 0;
            done("not back in the world after 2 minutes, screen " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()));
            return;
        }
        try {
            if (rejoin == 1 && mc.level == null && rejoinTicks > 60) {
                rejoin = 2;
                mc.createWorldOpenFlows().openWorld(world, () -> LOG.warn("UCPLAY world open cancelled"));
            } else if (rejoin == 2 && mc.level != null && mc.player != null && mc.gui.overlay() == null && mc.gui.screen() == null) {
                rejoin = 0;
                waitTicks = 100;
                done("");
            }
        } catch (Throwable e) {
            rejoin = 0;
            LOG.error("UCPLAY {} {} FAILED {}", next, pending, e.toString(), e);
            pending = null;
        }
    }

    private static void look(LocalPlayer player, Vec3 to) {
        Vec3 d = to.subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        player.setXRot((float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    }

    private static CreativeModeTab tab(String name) {
        if (name.matches("\\d+")) {
            return BuiltInRegistries.CREATIVE_MODE_TAB.byId(Integer.parseInt(name));
        }
        return BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse(name));
    }

    /** Runs the command on the server thread; the result is "" or why it failed. */
    private void command(Minecraft mc, String text) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) throw new IllegalStateException("No integrated server");
        CompletableFuture<String> result = new CompletableFuture<>();
        command = result;
        var id = mc.player.getUUID();
        server.execute(() -> {
            StringBuilder said = new StringBuilder();
            boolean[] ok = {false, false};
            try {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                CommandSource capture = new CommandSource() {
                    @Override
                    public void sendSystemMessage(Component message) {
                        said.append(message.getString()).append(' ');
                    }

                    @Override
                    public boolean acceptsSuccess() {
                        return true;
                    }

                    @Override
                    public boolean acceptsFailure() {
                        return true;
                    }

                    @Override
                    public boolean shouldInformAdmins() {
                        return false;
                    }
                };
                CommandSourceStack source = server.createCommandSourceStack().withSource(capture);
                if (player != null) {
                    source = source.withEntity(player).withLevel(player.level()).withPosition(player.position());
                }
                source = source.withCallback((success, value) -> {
                    ok[0] = true;
                    ok[1] |= success;
                });
                server.getCommands().performPrefixedCommand(source, text);
                if (said.length() > 0) LOG.info("UCPLAY said {}", said.toString().strip());
                result.complete(ok[1] ? "" : said.length() == 0 ? "no success reported" : said.toString().strip());
            } catch (Throwable e) {
                LOG.error("UCPLAY command {} threw", text, e);
                result.complete(e.toString());
            }
        });
    }
}
