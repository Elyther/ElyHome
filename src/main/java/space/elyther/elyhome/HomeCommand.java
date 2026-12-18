package space.elyther.elyhome;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class HomeCommand implements CommandExecutor {

    private final JavaPlugin plugin;
    private final HomeManager manager;

    public HomeCommand(JavaPlugin plugin, HomeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    private Component text(String value, NamedTextColor color) {
        return Component.text(value, color);
    }

    private ActionButton button(
            String title,
            Material material,
            String command,
            NamedTextColor color
    ) {
        return ActionButton.builder(text(title, color))
                .tooltip(text(
                        "Tıklamak için seç",
                        NamedTextColor.GRAY
                ))
                .action(DialogAction.staticAction(
                        ClickEvent.runCommand(command)
                ))
                .build();
    }

    private DialogBody item(Material material) {
        return DialogBody.item(new ItemStack(material))
                .showTooltip(true)
                .showDecorations(false)
                .width(32)
                .height(32)
                .build();
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komutu yalnızca oyuncular kullanabilir.");
            return true;
        }

        switch (command.getName().toLowerCase()) {

            case "home" -> {

                if (args.length == 0) {
                    openDialog(player);
                    return true;
                }

                if (args[0].equalsIgnoreCase("menu")
                        && args.length >= 2) {

                    openHomeMenu(player, args[1]);
                    return true;
                }

                if (args[0].equalsIgnoreCase("confirmdelete")
                        && args.length >= 2) {

                    openDeleteConfirmation(player, args[1]);
                    return true;
                }

                if (args[0].equalsIgnoreCase("delete")
                        && args.length >= 2) {

                    boolean deleted = manager.delete(player, args[1]);

                    player.sendMessage(text(
                            deleted
                                    ? "Ev başarıyla silindi."
                                    : "Ev bulunamadı.",
                            deleted
                                    ? NamedTextColor.GREEN
                                    : NamedTextColor.RED
                    ));

                    openDialog(player);
                    return true;
                }

                if (args[0].equalsIgnoreCase("rename")
                        && args.length == 3) {

                    boolean result = manager.rename(
                            player,
                            args[1],
                            args[2]
                    );

                    player.sendMessage(text(
                            result
                                    ? "Ev adı başarıyla değiştirildi."
                                    : "Yeni ev adı geçersiz veya zaten kullanılıyor.",
                            result
                                    ? NamedTextColor.GREEN
                                    : NamedTextColor.RED
                    ));

                    openDialog(player);
                    return true;
                }

                teleport(player, args[0]);
                return true;
            }

            case "sethome" -> {

                String name = args.length == 0
                        ? "home"
                        : args[0];

                boolean success = manager.set(
                        player,
                        name,
                        player.getLocation()
                );

                player.sendMessage(text(
                        success
                                ? "Ev başarıyla kaydedildi: " + name
                                : "Ev limiti dolu veya ev adı geçersiz!",
                        success
                                ? NamedTextColor.GREEN
                                : NamedTextColor.RED
                ));

                return true;
            }

            case "delhome" -> {

                if (args.length == 0) {
                    player.sendMessage(
                            "Kullanım: /delhome <isim>"
                    );
                    return true;
                }

                boolean deleted = manager.delete(
                        player,
                        args[0]
                );

                player.sendMessage(text(
                        deleted
                                ? "Ev silindi."
                                : "Ev bulunamadı.",
                        deleted
                                ? NamedTextColor.GREEN
                                : NamedTextColor.RED
                ));

                return true;
            }
        }

        return true;
    }

    // IŞINLANMA
    private void teleport(Player player, String name) {

        Home home = manager.find(player, name);

        if (home == null) {
            player.sendMessage(text(
                    "Ev bulunamadı!",
                    NamedTextColor.RED
            ));
            return;
        }

        Location saved = home.location();

        if (saved == null || saved.getWorld() == null) {
            player.sendMessage(text(
                    "Ev dünyası bulunamadı!",
                    NamedTextColor.RED
            ));
            return;
        }

        String worldName = saved.getWorld().getName();

        World world = Bukkit.getWorld(worldName);

        if (world == null) {

            File folder = new File(
                    Bukkit.getWorldContainer(),
                    worldName
            );

            if (!new File(folder, "level.dat").exists()) {
                player.sendMessage(text(
                        "Ev dünyası bulunamadı!",
                        NamedTextColor.RED
                ));
                return;
            }

            world = Bukkit.createWorld(
                    new WorldCreator(worldName)
            );
        }

        if (world == null) {
            player.sendMessage(text(
                    "Dünya yüklenemedi!",
                    NamedTextColor.RED
            ));
            return;
        }

        Location destination = new Location(
                world,
                saved.getX(),
                saved.getY(),
                saved.getZ(),
                saved.getYaw(),
                saved.getPitch()
        );

        player.sendMessage(text(
                "Evine ışınlanıyorsun...",
                NamedTextColor.YELLOW
        ));

        player.teleportAsync(destination).thenAccept(success ->
                Bukkit.getScheduler().runTask(plugin, () -> {

                    if (!player.isOnline()) {
                        return;
                    }

                    player.sendMessage(text(
                            success
                                    ? "Evine ışınlandın: " + name
                                    : "Işınlanma başarısız!",
                            success
                                    ? NamedTextColor.GREEN
                                    : NamedTextColor.RED
                    ));
                })
        );
    }

    // ANA EV MENÜSÜ
    private void openDialog(Player player) {

        List<Home> homes = manager.list(player);

        List<ActionButton> buttons = new ArrayList<>();
        List<DialogBody> bodies = new ArrayList<>();

        bodies.add(item(Material.COMPASS));

        bodies.add(DialogBody.plainMessage(
                text(
                        "Evlerinizi buradan yönetin.",
                        NamedTextColor.GRAY
                )
        ));

        for (Home home : homes) {

            buttons.add(button(
                    "🏠 " + home.name(),
                    Material.OAK_DOOR,
                    "/home menu " + home.name(),
                    NamedTextColor.AQUA
            ));
        }

        buttons.add(button(
                "💎 Ev Oluştur",
                Material.EMERALD,
                "/sethome",
                NamedTextColor.GREEN
        ));

        int limit = manager.limit(player);

        String max = limit == Integer.MAX_VALUE
                ? "∞"
                : String.valueOf(limit);

        bodies.add(DialogBody.plainMessage(
                text(
                        "Evler: " + homes.size() + " / " + max,
                        NamedTextColor.YELLOW
                )
        ));

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text(
                                "ElyHome",
                                NamedTextColor.AQUA
                        )
                )
                .body(bodies)
                .canCloseWithEscape(true)
                .build())
                .type(DialogType.multiAction(
                        buttons,
                        null,
                        2
                ))
        );

        player.showDialog(dialog);
    }

    // EV YÖNETİM MENÜSÜ
    private void openHomeMenu(Player player, String name) {

        Home home = manager.find(player, name);

        if (home == null) {
            player.sendMessage(text(
                    "Ev bulunamadı!",
                    NamedTextColor.RED
            ));
            return;
        }

        Location loc = home.location();

        List<DialogBody> bodies = List.of(

                item(Material.OAK_DOOR),

                DialogBody.plainMessage(
                        text(
                                "Ev: " + name,
                                NamedTextColor.AQUA
                        )
                ),

                DialogBody.plainMessage(
                        text(
                                "Dünya: " + loc.getWorld().getName(),
                                NamedTextColor.GRAY
                        )
                ),

                DialogBody.plainMessage(
                        text(
                                "Koordinatlar: "
                                        + loc.getBlockX() + ", "
                                        + loc.getBlockY() + ", "
                                        + loc.getBlockZ(),
                                NamedTextColor.GRAY
                        )
                )
        );

        List<ActionButton> buttons = List.of(

                button(
                        "🧭 Işınlan",
                        Material.ENDER_PEARL,
                        "/home " + name,
                        NamedTextColor.GREEN
                ),

                button(
                        "✏ İsmi Değiştir",
                        Material.NAME_TAG,
                        "/tellraw @s {\"text\":\"Yeni adı değiştirmek için: /home rename "
                                + name
                                + " YENI_ISIM\",\"color\":\"yellow\"}",
                        NamedTextColor.YELLOW
                ),

                button(
                        "🗑 Evi Sil",
                        Material.TNT,
                        "/home confirmdelete " + name,
                        NamedTextColor.RED
                ),

                button(
                        "⬅ Geri Dön",
                        Material.ARROW,
                        "/home",
                        NamedTextColor.GRAY
                )
        );

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text(
                                "Ev Yönetimi: " + name,
                                NamedTextColor.AQUA
                        )
                )
                .body(bodies)
                .canCloseWithEscape(true)
                .build())
                .type(DialogType.multiAction(
                        buttons,
                        null,
                        2
                ))
        );

        player.showDialog(dialog);
    }

    // EV SİLME ONAY MENÜSÜ
    private void openDeleteConfirmation(
            Player player,
            String name
    ) {

        if (manager.find(player, name) == null) {
            player.sendMessage(text(
                    "Ev bulunamadı!",
                    NamedTextColor.RED
            ));
            return;
        }

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text(
                                "Evi Sil?",
                                NamedTextColor.RED
                        )
                )
                .body(List.of(

                        item(Material.TNT),

                        DialogBody.plainMessage(
                                text(
                                        name + " adlı evi silmek istediğinize emin misiniz?",
                                        NamedTextColor.YELLOW
                                )
                        ),

                        DialogBody.plainMessage(
                                text(
                                        "Bu işlem geri alınamaz!",
                                        NamedTextColor.RED
                                )
                        )
                ))
                .canCloseWithEscape(true)
                .build())
                .type(DialogType.confirmation(

                        button(
                                "Evet, Sil",
                                Material.RED_CONCRETE,
                                "/home delete " + name,
                                NamedTextColor.RED
                        ),

                        button(
                                "Vazgeç",
                                Material.LIME_CONCRETE,
                                "/home",
                                NamedTextColor.GREEN
                        )
                ))
        );

        player.showDialog(dialog);
    }
}
