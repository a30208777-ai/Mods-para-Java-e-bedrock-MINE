package br.onemapas.container.api;

import java.util.Collection;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** API publica do One Mapas Official Mods Container, usada pelos mods de raca. */
public interface OneMapasApi {

    /** Registra uma raca. Chame no onEnable do seu mod. */
    void registrar(Plugin dono, Raca raca);

    /** Remove a raca (chame no onDisable). Jogadores dela voltam a forma normal. */
    void desregistrar(String id);

    Optional<Raca> raca(String id);

    Collection<Raca> racas();

    /** Raca atual do jogador (vazia se nao tiver ou se o mod dela nao estiver instalado). */
    Optional<Raca> racaDe(Player p);

    boolean transformado(Player p);

    /** Define a raca (null remove). Dispara {@link br.onemapas.container.api.eventos.RacaDefinidaEvent}. */
    boolean definirRaca(Player p, Raca raca);

    /** Liga/desliga a transformacao. Retorna true se mudou. */
    boolean transformar(Player p, boolean transformar, boolean forcado);
}
