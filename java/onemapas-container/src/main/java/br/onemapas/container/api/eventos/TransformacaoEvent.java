package br.onemapas.container.api.eventos;

import br.onemapas.container.api.Raca;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Disparado antes de um jogador transformar (transformando=true) ou voltar ao normal. */
public class TransformacaoEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Raca raca;
    private final boolean transformando;
    private final boolean forcado;
    private boolean cancelado;

    public TransformacaoEvent(@NotNull Player p, @NotNull Raca raca, boolean transformando, boolean forcado) {
        super(p);
        this.raca = raca;
        this.transformando = transformando;
        this.forcado = forcado;
    }

    public @NotNull Raca raca() { return raca; }
    public boolean transformando() { return transformando; }
    public boolean forcado() { return forcado; }
    @Override public boolean isCancelled() { return cancelado; }
    @Override public void setCancelled(boolean c) { cancelado = c; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
