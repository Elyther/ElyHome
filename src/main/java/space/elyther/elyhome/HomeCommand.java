package space.elyther.elyhome;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.ClickCallback;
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

    // DÜYMƏ
    private ActionButton button(
            String title,
            String command,
            NamedTextColor color
    ) {
        return ActionButton.builder(text(title, color))
                .tooltip(text("Tıklamak için seç", NamedTextColor.GRAY))
                .action(DialogAction.staticAction(
                        ClickEvent.runCommand(command)
                ))
                .build();
    }

    // ITEM + YANINDA YAZI
    private DialogBody item(
            Material material,
            String description,
            NamedTextColor color
    ) {
        return DialogBody.item(new ItemStack(material))
                .description(
                        DialogBody.plainMessage(
                                text(description, color)
                        )
                )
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
            sender.sendMessage(
                    "Bu komutu yalnızca oyuncular kullanabilir."
            );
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

                if (args[0].equalsIgnoreCase("renamegui")
                        && args.length >= 2) {

                    openRenameDialog(player, args[1]);
                    return true;
                }

                // EV SİLME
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

                // KOMUTLA EV ADI DEĞİŞTİRME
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
                    player.sendMessage("Kullanım: /delhome <isim>");
                    return true;
                }

                boolean deleted = manager.delete(player, args[0]);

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
                player.sendMessage("Ev dünyası bulunamadı!");
                return;
            }

            world = Bukkit.createWorld(
                    new WorldCreator(worldName)
            );
        }

        if (world == null) {
            player.sendMessage("Dünya yüklenemedi!");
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

                    if (!player.isOnline()) return;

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

    // ANA MENÜ
    private void openDialog(Player player) {

        List<Home> homes = manager.list(player);

        List<ActionButton> buttons = new ArrayList<>();
        List<DialogBody> bodies = new ArrayList<>();

        bodies.add(item(
                Material.COMPASS,
                "Evlerinizi buradan yönetin.",
                NamedTextColor.GRAY
        ));

        for (Home home : homes) {

            bodies.add(item(
                    Material.RED_BED,
                    home.name(),
                    NamedTextColor.AQUA
            ));

            buttons.add(button(
                    home.name(),
                    "/home menu " + home.name(),
                    NamedTextColor.AQUA
            ));
        }

        bodies.add(item(
                Material.EMERALD,
                "Ev Oluştur",
                NamedTextColor.GREEN
        ));

        buttons.add(button(
                "Ev Oluştur",
                "/sethome",
                NamedTextColor.GREEN
        ));

        int limit = manager.limit(player);

        String max = limit == Integer.MAX_VALUE
                ? "∞"
                : String.valueOf(limit);

        bodies.add(item(
                Material.PAPER,
                "Evler: " + homes.size() + " / " + max,
                NamedTextColor.YELLOW
        ));

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text("ElyHome", NamedTextColor.AQUA)
                )
                .body(bodies)
                .canCloseWithEscape(true)
                .build())
                .type(DialogType.multiAction(buttons, null, 2))
        );

        player.showDialog(dialog);
    }

    // EV İDARƏETMƏ MENÜSÜ
    private void openHomeMenu(Player player, String name) {

        Home home = manager.find(player, name);

        if (home == null) {
            player.sendMessage("Ev bulunamadı!");
            return;
        }

        String worldName = home.location().getWorld() != null
                ? home.location().getWorld().getName()
                : "Bilinmiyor";

        List<DialogBody> bodies = List.of(

                item(
                        Material.OAK_DOOR,
                        "Ev: " + name,
                        NamedTextColor.AQUA
                ),

                item(
                        Material.GRASS_BLOCK,
                        "Dünya: " + worldName,
                        NamedTextColor.GRAY
                ),

                item(
                        Material.ENDER_PEARL,
                        "Işınlan",
                        NamedTextColor.GREEN
                ),

                item(
                        Material.NAME_TAG,
                        "İsmi Değiştir",
                        NamedTextColor.YELLOW
                ),

                item(
                        Material.TNT,
                        "Evi Sil",
                        NamedTextColor.RED
                ),

                item(
                        Material.ARROW,
                        "Geri Dön",
                        NamedTextColor.GRAY
                )
        );

        List<ActionButton> buttons = List.of(

                button(
                        "Işınlan",
                        "/home " + name,
                        NamedTextColor.GREEN
                ),

                button(
                        "İsmi Değiştir",
                        "/home renamegui " + name,
                        NamedTextColor.YELLOW
                ),

                button(
                        "Evi Sil",
                        "/home confirmdelete " + name,
                        NamedTextColor.RED
                ),

                button(
                        "Geri Dön",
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
                .type(DialogType.multiAction(buttons, null, 2))
        );

        player.showDialog(dialog);
    }

    // EV ADI DEĞİŞTİRME
    private void openRenameDialog(Player player, String oldName) {

        if (manager.find(player, oldName) == null) {
            player.sendMessage("Ev bulunamadı!");
            return;
        }

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text(
                                "Ev İsmini Değiştir",
                                NamedTextColor.YELLOW
                        )
                )
                .body(List.of(
                        item(
                                Material.NAME_TAG,
                                "Yeni ev ismini aşağıya yazın.",
                                NamedTextColor.GRAY
                        )
                ))
                .inputs(List.of(
                        DialogInput.text(
                                "new_name",
                                text(
                                        "Yeni Ev İsmi",
                                        NamedTextColor.YELLOW
                                )
                        )
                        .initial(oldName)
                        .maxLength(16)
                        .width(300)
                        .labelVisible(true)
                        .build()
                ))
                .canCloseWithEscape(true)
                .build())
                .type(DialogType.confirmation(

                        ActionButton.builder(
                                text(
                                        "Kaydet",
                                        NamedTextColor.GREEN
                                )
                        )
                        .tooltip(text(
                                "Yeni ismi kaydet",
                                NamedTextColor.GRAY
                        ))
                        .action(DialogAction.customClick(
                                (view, audience) -> {

                                    if (!(audience instanceof Player target)) {
                                        return;
                                    }

                                    String newName = view.getText("new_name");

                                    if (newName == null || newName.isBlank()) {
                                        target.sendMessage(text(
                                                "Yeni ev ismi boş olamaz!",
                                                NamedTextColor.RED
                                        ));
                                        return;
                                    }

                                    boolean success = manager.rename(
                                            target,
                                            oldName,
                                            newName.trim()
                                    );

                                    target.sendMessage(text(
                                            success
                                                    ? "Ev adı başarıyla değiştirildi!"
                                                    : "Yeni ev adı geçersiz veya zaten kullanılıyor.",
                                            success
                                                    ? NamedTextColor.GREEN
                                                    : NamedTextColor.RED
                                    ));

                                    openDialog(target);
                                },
                                ClickCallback.Options.builder()
                                        .uses(1)
                                        .build()
                        ))
                        .build(),

                        button(
                                "Vazgeç",
                                "/home menu " + oldName,
                                NamedTextColor.RED
                        )
                ))
        );

        player.showDialog(dialog);
    }

    // EV SİLME ONAYI
    private void openDeleteConfirmation(
            Player player,
            String name
    ) {

        if (manager.find(player, name) == null) {
            player.sendMessage("Ev bulunamadı!");
            return;
        }

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(
                        text("Evi Sil?", NamedTextColor.RED)
                )
                .body(List.of(

                        item(
                                Material.TNT,
                                name + " adlı evi silmek istediğinize emin misiniz?",
                                NamedTextColor.YELLOW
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
                                "/home delete " + name,
                                NamedTextColor.RED
                        ),

                        button(
                                "Vazgeç",
                                "/home menu " + name,
                                NamedTextColor.GREEN
                        )
                ))
        );

        player.showDialog(dialog);
    }
}
