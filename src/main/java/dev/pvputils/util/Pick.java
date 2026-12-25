package dev.pvputils.util;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Datei-Fenster vom Computer zum Auswählen eines Bildes. Geht es nicht auf, öffnet sich der Ordner. */
public final class Pick {
    private Pick() {}
    private static volatile boolean open;
    public static void image(String title, Path folder, Consumer<List<Path>> done) {
        if (open) return; open = true; MinecraftClient mc = MinecraftClient.getInstance();
        Runnable r = () -> {
            try (MemoryStack st = MemoryStack.stackPush()) {
                var f = st.mallocPointer(3); f.put(st.UTF8("*.png")).put(st.UTF8("*.jpg")).put(st.UTF8("*.jpeg")).flip(); String s = TinyFileDialogs.tinyfd_openFileDialog(title, null, f, "Bilder (PNG, JPG)", true);
                if (s != null) { List<Path> l = java.util.Arrays.stream(s.split("\\|")).map(Path::of).toList(); mc.execute(() -> done.accept(l)); }
            } catch (Throwable t) { folder(folder); } finally { open = false; }
        };
        // auf dem Mac muss das Fenster vom Haupt-Thread kommen, sonst läuft das Spiel einfach weiter
        if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac")) r.run(); else { Thread t = new Thread(r, "BankPvP-Datei"); t.setDaemon(true); t.start(); }
    }
    public static void folder(Path p) { try { java.nio.file.Files.createDirectories(p); net.minecraft.util.Util.getOperatingSystem().open(p); } catch (Exception ignored) {} }
}
