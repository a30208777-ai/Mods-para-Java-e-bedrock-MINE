package br.onemapas.container.api.eventos;

import br.onemapas.container.api.Raca;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Disparado quando um jogador escolhe/troca/perde a raca. Pode ser cancelado. */
public class RacaDefinidaEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Raca anterior;
    private final Raca nova;
    private boolean cancelado;

    public RacaDefinidaEvent(@NotNull Player p, @Nullable Raca anterior, @Nullable Raca nova) {
        super(p);
        this.anterior = anterior;
        this.nova = nova;
    }

    public @Nullable Raca anterior() { return anterior; }
    public @Nullable Raca nova() { return nova; }
    @Override public boolean isCancelled() { return cancelado; }
    @Override public void setCancelled(boolean c) { cancelado = c; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
