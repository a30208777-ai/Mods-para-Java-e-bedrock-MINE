package br.onemapas.container.interno;

import java.util.ArrayList;
import java.util.List;

import br.onemapas.container.OneMapasContainer;
import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** /raca menu | escolher <id> | transformar | info | lista | remover | definir <jogador> <id|nenhuma> */
public final class ComandoRaca implements TabExecutor {

    private final OneMapasContainer pl;

    public ComandoRaca(OneMapasContainer pl) { this.pl = pl; }

    static void escolher(OneMapasContainer pl, Player p, String id) {
        Raca r = pl.raca(id).orElse(null);
        if (r == null) {
            p.sendMessage(Component.text("Raca desconhecida: " + id, NamedTextColor.RED));
            return;
        }
        if (!r.permitida(p)) {
            p.sendMessage(Component.text("Somente operadores podem pegar a raca " + r.nome() + ".", NamedTextColor.RED));
            return;
        }
        String atual = pl.idRaca(p);
        if (r.id().equals(atual)) {
            p.sendMessage(Component.text("Voce ja e " + r.nome() + ".", NamedTextColor.YELLOW));
            return;
        }
        if (atual != null && !pl.getConfig().getBoolean("permitir-trocar-raca", true) && !p.hasPermission("onemapas.admin")) {
            p.sendMessage(Component.text("Neste servidor a escolha de raca e permanente.", NamedTextColor.RED));
            return;
        }
        pl.definirRaca(p, r);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command c, @NotNull String l, String @NotNull [] a) {
        String sub = a.length == 0 ? "menu" : a[0].toLowerCase();
        switch (sub) {
            case "lista" -> {
                s.sendMessage(Component.text("Racas instaladas (" + pl.racas().size() + "):", NamedTextColor.GOLD));
                for (Raca r : pl.racas()) {
                    s.sendMessage(Component.text(" - ", NamedTextColor.GRAY).append(Component.text(r.nome(), r.cor()))
                            .append(Component.text(" [" + r.id() + "] mod: " + pl.donoDe(r.id()).getName(), NamedTextColor.GRAY)));
                }
                return true;
            }
            case "definir" -> {
                if (!s.hasPermission("onemapas.admin")) {
                    s.sendMessage(Component.text("Sem permissao.", NamedTextColor.RED));
                    return true;
                }
                if (a.length < 3) {
                    s.sendMessage(Component.text("Uso: /raca definir <jogador> <raca|nenhuma>", NamedTextColor.RED));
                    return true;
                }
                Player alvo = Bukkit.getPlayerExact(a[1]);
                if (alvo == null) {
                    s.sendMessage(Component.text("Jogador offline.", NamedTextColor.RED));
                    return true;
                }
                if (a[2].equalsIgnoreCase("nenhuma")) {
                    pl.definirRaca(alvo, null);
                } else {
                    Raca r = pl.raca(a[2]).orElse(null);
                    if (r == null) {
                        s.sendMessage(Component.text("Raca desconhecida.", NamedTextColor.RED));
                        return true;
                    }
                    if (!r.permitida(alvo)) {
                        s.sendMessage(Component.text(alvo.getName() + " nao e operador; a raca " + r.nome() + " e so para operadores.", NamedTextColor.RED));
                        return true;
                    }
                    pl.definirRaca(alvo, r);
                }
                s.sendMessage(Component.text("Feito.", NamedTextColor.GREEN));
                return true;
            }
            default -> { }
        }

        if (!(s instanceof Player p)) {
            s.sendMessage("Use: /raca lista | /raca definir <jogador> <raca>");
            return true;
        }
        switch (sub) {
            case "menu" -> MenuRacas.abrir(pl, p);
            case "itens" -> pl.itens().entregar(p);
            case "escolher" -> {
                if (a.length < 2) MenuRacas.abrir(pl, p);
                else escolher(pl, p, a[1]);
            }
            case "transformar", "t" -> {
                if (pl.racaDe(p).isEmpty()) {
                    p.sendMessage(Component.text("Escolha uma raca primeiro: /raca", NamedTextColor.RED));
                } else {
                    pl.transformar(p, !pl.transformado(p), false);
                }
            }
            case "info" -> {
                Raca r = pl.racaDe(p).orElse(null);
                if (r == null) {
                    p.sendMessage(Component.text("Voce nao tem raca. Use /raca", NamedTextColor.YELLOW));
                } else {
                    p.sendMessage(Component.text("Raca: ", NamedTextColor.GOLD).append(Component.text(r.nome(), r.cor()))
                            .append(Component.text(pl.transformado(p) ? " (" + r.nomeTransformacao() + ")" : " (forma normal)", NamedTextColor.GRAY)));
                    for (String linha : r.descricao()) p.sendMessage(Component.text(" " + linha, NamedTextColor.GRAY));
                }
            }
            case "remover" -> {
                if (!pl.getConfig().getBoolean("permitir-trocar-raca", true) && !p.hasPermission("onemapas.admin")) {
                    p.sendMessage(Component.text("Neste servidor a escolha de raca e permanente.", NamedTextColor.RED));
                } else {
                    pl.definirRaca(p, null);
                }
            }
            default -> p.sendMessage(Component.text("/raca [menu|escolher <raca>|transformar|itens|info|lista|remover]", NamedTextColor.YELLOW));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command c, @NotNull String l, String @NotNull [] a) {
        List<String> r = new ArrayList<>();
        if (a.length == 1) {
            for (String x : List.of("menu", "escolher", "transformar", "itens", "info", "lista", "remover", "definir")) {
                if (x.startsWith(a[0].toLowerCase())) r.add(x);
            }
        } else if (a.length == 2 && a[0].equalsIgnoreCase("escolher")) {
            pl.racas().forEach(x -> { if (x.id().startsWith(a[1].toLowerCase())) r.add(x.id()); });
        } else if (a.length == 2 && a[0].equalsIgnoreCase("definir")) {
            Bukkit.getOnlinePlayers().forEach(p -> r.add(p.getName()));
        } else if (a.length == 3 && a[0].equalsIgnoreCase("definir")) {
            pl.racas().forEach(x -> r.add(x.id()));
            r.add("nenhuma");
        }
        return r;
    }
}
