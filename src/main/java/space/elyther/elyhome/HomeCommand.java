package space.elyther.elyhome;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickEvent;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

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

        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }

        switch (command.getName().toLowerCase()) {

            case "home" -> {
                if (args.length > 0) {
                    teleport(p, args[0]);
                } else {
                    openDialog(p);
                }
            }

            case "sethome" -> {
                String name = args.length == 0 ? "home" : args[0];

                if (manager.set(p, name, p.getLocation())) {
                    p.sendMessage(
                            Component.text(
                                    "Home saved: " + name,
                                    NamedTextColor.GREEN
                            )
                    );
                } else {
                    p.sendMessage(
                            Component.text(
                                    "Home limit reached or invalid name (1-16 letters/numbers).",
                                    NamedTextColor.RED
                            )
                    );
                }
            }

            case "delhome" -> {
                if (args.length == 0) {
                    p.sendMessage(
                            Component.text(
                                    "Usage: /delhome <name>",
                                    NamedTextColor.YELLOW
                            )
                    );
                } else {
                    p.sendMessage(
                            manager.delete(p, args[0])
                                    ? Component.text("Home deleted.", NamedTextColor.GREEN)
                                    : Component.text("Home not found.", NamedTextColor.RED)
                    );
                }
            }
        }

        return true;
    }

    private void teleport(Player p, String name) {

        Home h = manager.find(p, name);

        if (h == null) {
            p.sendMessage(
                    Component.text("Home not found.", NamedTextColor.RED)
            );
            return;
        }

        p.teleportAsync(h.location()).thenAccept(ok -> {
            if (ok) {
                p.sendMessage(
                        Component.text(
                                "Teleported to " + h.name(),
                                NamedTextColor.GREEN
                        )
                );
            }
        });
    }

    private void openDialog(Player p) {

        List<ActionButton> buttons = new ArrayList<>();

        // Mövcud evlər
        for (Home h : manager.list(p)) {

            buttons.add(
                    ActionButton.builder(
                            Component.text(
                                    "⌂  " + h.name(),
                                    NamedTextColor.AQUA
                            )
                    )
                    .tooltip(
                            Component.text(
                                    "Teleport to " + h.name()
                            )
                    )
                    .action(
                            DialogAction.staticAction(
                                    ClickEvent.runCommand("/home " + h.name())
                            )
                    )
                    .build()
            );
        }

        // Yeni ev yaratmaq
        buttons.add(
                ActionButton.builder(
                        Component.text(
                                "+ Create home",
                                NamedTextColor.GREEN
                        )
                )
                .tooltip(
                        Component.text("Create your default home")
                )
                .action(
                        DialogAction.staticAction(
                                ClickEvent.runCommand("/sethome")
                        )
                )
                .build()
        );

        String max = manager.limit(p) == Integer.MAX_VALUE
                ? "∞"
                : String.valueOf(manager.limit(p));

        Dialog dialog = Dialog.create(builder -> builder.empty()

                .base(
                        DialogBase.builder(
                                Component.text(
                                        "ElyHome",
                                        NamedTextColor.AQUA
                                )
                        )
                        .body(
                                List.of(
                                        DialogBody.plainMessage(
                                                Component.text(
                                                        "Homes: "
                                                                + manager.list(p).size()
                                                                + " / "
                                                                + max,
                                                        NamedTextColor.GRAY
                                                )
                                        ),

                                        DialogBody.plainMessage(
                                                Component.text(
                                                        "Select a home to teleport. Use /sethome <name> for named homes and /delhome <name> to delete.",
                                                        NamedTextColor.WHITE
                                                )
                                        )
                                )
                        )
                        .canCloseWithEscape(true)
                        .build()
                )

                .type(
                        DialogType.multiAction(
                                buttons,
                                null,
                                2
                        )
                )
        );

        p.showDialog(dialog);
    }
}
