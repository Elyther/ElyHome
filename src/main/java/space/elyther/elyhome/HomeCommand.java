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
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
            String command,
            NamedTextColor color,
            String icon
    ) {

        Component label = Component.text(
                icon + " ",
                NamedTextColor.WHITE
        ).append(text(title, color));

        return ActionButton.builder(label)
                .width(220)
                .tooltip(text(
                        "Tıklamak için seç",
                        NamedTextColor.GRAY
                ))
                .action(DialogAction.staticAction(
                        ClickEvent.runCommand(command)
                ))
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

                if (args[0].equalsIgnoreCase("delete")
                        && args.length >= 2) {

                    boolean deleted = manager.delete(
                            player,
                            args[1]
                    );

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

                if (args[0].equalsIgnoreCase("otherteleport")
                        && args.length == 3) {

                    if (!player.isOp()) {
                        player.sendMessage(text(
                                "Bu komutu kullanma yetkiniz yok!",
                                NamedTextColor.RED
                        ));
                        return true;
                    }

                    try {

                        UUID uuid = UUID.fromString(args[1]);

                        Home home = manager.find(uuid, args[2]);

                        if (home == null) {
                            player.sendMessage(text(
                                    "Oyuncunun evi bulunamadı!",
                                    NamedTextColor.RED
                            ));
                            return true;
                        }

                        teleportLocation(
                                player,
                                home.location(),
                                args[2]
                        );

                    } catch (IllegalArgumentException e) {

                        player.sendMessage(text(
                                "Geçersiz oyuncu bilgisi!",
                                NamedTextColor.RED
                        ));
                    }

                    return true;
                }

                // Önce oyuncunun kendi evini kontrol et.
                Home ownHome = manager.find(player, args[0]);

                if (ownHome != null) {
                    teleport(player, args[0]);
                    return true;
                }

                // OP oyuncu başka oyuncunun evlerini görebilir.
                if (player.isOp()) {

                    OfflinePlayer target =
                            Bukkit.getOfflinePlayer(args[0]);

                    UUID uuid = target.getUniqueId();

                    if (manager.list(uuid).isEmpty()) {
                        player.sendMessage(text(
                                "Oyuncunun kayıtlı evi bulunamadı!",
                                NamedTextColor.RED
                        ));
                        return true;
                    }

                    if (args.length >= 2) {

                        Home targetHome = manager.find(
                                uuid,
                                args[1]
                        );

                        if (targetHome == null) {
                            player.sendMessage(text(
                                    "Oyuncunun bu isimde bir evi yok!",
                                    NamedTextColor.RED
                            ));
                            return true;
                        }

                        teleportLocation(
                                player,
                                targetHome.location(),
                                args[1]
                        );

                        return true;
                    }

                    openOtherPlayerHomes(
                            player,
                            target.getName() != null
                                    ? target.getName()
                                    : args[0],
                            uuid
                    );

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

        if (!manager.canUseHome(player, name)) {
            player.sendMessage(text(
                    "Bu eve erişmek için daha yüksek bir rütbeye ihtiyacınız var!",
                    NamedTextColor.RED
            ));
            return;
        }

        teleportLocation(
                player,
                home.location(),
                name
        );
    }

    // ORTAK IŞINLANMA
    private void teleportLocation(
            Player player,
            Location saved,
            String name
    ) {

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

    // BAŞKA OYUNCUNUN EVLERİ
    private void openOtherPlayerHomes(
            Player player,
            String targetName,
            UUID uuid
    ) {

        List<Home> homes = manager.list(uuid);

        List<ActionButton> buttons = new ArrayList<>();

        for (Home home : homes) {

            buttons.add(button(
                    home.name(),
                    "/home otherteleport "
                            + uuid + " "
                            + home.name(),
                    NamedTextColor.AQUA,
                    "⌂"
            ));
        }

        buttons.add(button(
                "Geri Dön",
                "/home",
                NamedTextColor.GRAY,
                "←"
        ));

        Dialog dialog = Dialog.create(builder -> builder.empty()

                .base(DialogBase.builder(
                        text(
                                targetName + " - Evleri",
                                NamedTextColor.AQUA
                        )
                )
                .body(List.of(
                        DialogBody.plainMessage(
                                text(
                                        "Toplam Ev: " + homes.size(),
                                        NamedTextColor.YELLOW
                                )
                        )
                ))
                .canCloseWithEscape(true)
                .build())

                .type(DialogType.multiAction(
                        buttons,
                        null,
                        1
                ))
        );

        player.showDialog(dialog);
    }

    // ANA MENÜ
    private void openDialog(Player player) {

        List<Home> homes = manager.list(player);

        List<ActionButton> buttons = new ArrayList<>();

        for (Home home : homes) {

            buttons.add(button(
                    home.name(),
                    "/home menu " + home.name(),
                    NamedTextColor.AQUA,
                    "⌂"
            ));
        }

        buttons.add(button(
                "Ev Oluştur",
                "/sethome",
                NamedTextColor.GREEN,
                "+"
        ));

        int limit = manager.limit(player);

        String max = limit == Integer.MAX_VALUE
                ? "∞"
                : String.valueOf(limit);

        List<DialogBody> bodies = List.of(
                DialogBody.plainMessage(
                        text(
                                "Evler: " + homes.size() + " / " + max,
                                NamedTextColor.YELLOW
                        )
                )
        );

        Dialog dialog = Dialog.create(builder -> builder.empty()

                .base(DialogBase.builder(
                        text("ElyHome", NamedTextColor.AQUA)
                )
                .body(bodies)
                .canCloseWithEscape(true)
                .build())

                .type(DialogType.multiAction(
                        buttons,
                        null,
                        1
                ))
        );

        player.showDialog(dialog);
    }

    // EV YÖNETİMİ
    private void openHomeMenu(
            Player player,
            String name
    ) {

        Home home = manager.find(player, name);

        if (home == null) {
            player.sendMessage("Ev bulunamadı!");
            return;
        }

        List<ActionButton> buttons = List.of(

                button(
                        "Işınlan",
                        "/home " + name,
                        NamedTextColor.GREEN,
                        "➤"
                ),

                button(
                        "İsmi Değiştir",
                        "/home renamegui " + name,
                        NamedTextColor.YELLOW,
                        "✎"
                ),

                button(
                        "Evi Sil",
                        "/home confirmdelete " + name,
                        NamedTextColor.RED,
                        "✖"
                ),

                button(
                        "Geri Dön",
                        "/home",
                        NamedTextColor.GRAY,
                        "←"
                )
        );

        Dialog dialog = Dialog.create(builder -> builder.empty()

                .base(DialogBase.builder(
                        text(name, NamedTextColor.AQUA)
                )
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

    // EV ADI DEĞİŞTİRME
    private void openRenameDialog(
            Player player,
            String oldName
    ) {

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
                        DialogBody.plainMessage(
                                text(
                                        "Yeni ev ismini aşağıya yazın.",
                                        NamedTextColor.GRAY
                                )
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
                                text("Kaydet", NamedTextColor.GREEN)
                        )

                        .width(220)

                        .action(DialogAction.customClick(
                                (view, audience) -> {

                                    if (!(audience instanceof Player target)) {
                                        return;
                                    }

                                    String newName =
                                            view.getText("new_name");

                                    if (newName == null ||
                                            newName.isBlank()) {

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
                                NamedTextColor.RED,
                                "←"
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
                                "/home delete " + name,
                                NamedTextColor.RED,
                                "✖"
                        ),

                        button(
                                "Vazgeç",
                                "/home menu " + name,
                                NamedTextColor.GREEN,
                                "←"
                        )
                ))
        );

        player.showDialog(dialog);
    }
}
