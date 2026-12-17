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
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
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
                if (args.length > 0) {
                    teleport(player, args[0]);
                } else {
                    openDialog(player);
                }
            }

            case "sethome" -> {
                String name = args.length == 0 ? "home" : args[0];

                if (manager.set(player, name, player.getLocation())) {
                    player.sendMessage(Component.text(
                            "Ev kaydedildi: " + name,
                            NamedTextColor.GREEN
                    ));
                } else {
                    player.sendMessage(Component.text(
                            "Ev limiti dolu veya ev adı geçersiz!",
                            NamedTextColor.RED
                    ));
                }
            }

            case "delhome" -> {
                if (args.length == 0) {
                    player.sendMessage(Component.text(
                            "Kullanım: /delhome <isim>",
                            NamedTextColor.YELLOW
                    ));
                } else {
                    boolean deleted = manager.delete(player, args[0]);

                    player.sendMessage(Component.text(
                            deleted ? "Ev silindi." : "Ev bulunamadı.",
                            deleted ? NamedTextColor.GREEN : NamedTextColor.RED
                    ));
                }
            }
        }

        return true;
    }

    private void teleport(Player player, String name) {

        Home home = manager.find(player, name);

        if (home == null) {
            player.sendMessage(Component.text(
                    "Ev bulunamadı veya dünya yüklenemedi!",
                    NamedTextColor.RED
            ));
            return;
        }

        Location saved = home.location();

        String worldName = saved.getWorld().getName();

        World world = Bukkit.getWorld(worldName);

        if (world == null) {

            File worldFolder = new File(
                    Bukkit.getWorldContainer(),
                    worldName
            );

            if (!new File(worldFolder, "level.dat").exists()) {
                player.sendMessage(Component.text(
                        "Evin bulunduğu dünya bulunamadı!",
                        NamedTextColor.RED
                ));
                return;
            }

            world = Bukkit.createWorld(new WorldCreator(worldName));
        }

        if (world == null) {
            player.sendMessage(Component.text(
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

        player.sendMessage(Component.text(
                "Evine ışınlanıyorsun...",
                NamedTextColor.YELLOW
        ));

        player.teleportAsync(destination).thenAccept(success -> {
            Bukkit.getScheduler().runTask(plugin, () -> {

                if (!player.isOnline()) return;

                player.sendMessage(Component.text(
                        success
                                ? "Evine ışınlandın: " + name
                                : "Işınlanma başarısız oldu!",
                        success
                                ? NamedTextColor.GREEN
                                : NamedTextColor.RED
                ));
            });
        });
    }

    private void openDialog(Player player) {

        List<Home> homes = manager.list(player);
        List<ActionButton> buttons = new ArrayList<>();

        for (Home home : homes) {

            buttons.add(
                    ActionButton.builder(
                            Component.text(
                                    "⌂  " + home.name(),
                                    NamedTextColor.AQUA
                            )
                    )
                    .tooltip(Component.text("Bu eve ışınlan"))
                    .action(DialogAction.staticAction(
                            ClickEvent.runCommand("/home " + home.name())
                    ))
                    .build()
            );
        }

        buttons.add(
                ActionButton.builder(
                        Component.text(
                                "+ Ev oluştur",
                                NamedTextColor.GREEN
                        )
                )
                .tooltip(Component.text("Yeni ev oluştur"))
                .action(DialogAction.staticAction(
                        ClickEvent.runCommand("/sethome")
                ))
                .build()
        );

        int limit = manager.limit(player);

        String max = limit == Integer.MAX_VALUE
                ? "∞"
                : String.valueOf(limit);

        Dialog dialog = Dialog.create(builder -> builder.empty()

                .base(DialogBase.builder(
                        Component.text("ElyHome", NamedTextColor.AQUA)
                )
                .body(List.of(
                        DialogBody.plainMessage(
                                Component.text(
                                        "Evler: " + homes.size() + " / " + max,
                                        NamedTextColor.GRAY
                                )
                        ),
                        DialogBody.plainMessage(
                                Component.text(
                                        "Işınlanmak için evini seç.",
                                        NamedTextColor.WHITE
                                )
                        )
                ))
                .canCloseWithEscape(true)
                .build())

                .type(DialogType.multiAction(buttons, null, 2))
        );

        player.showDialog(dialog);
    }
}
