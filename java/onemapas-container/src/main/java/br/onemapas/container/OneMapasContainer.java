package br.onemapas.container;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.onemapas.container.api.OneMapasApi;
import br.onemapas.container.api.Raca;
import br.onemapas.container.api.eventos.RacaDefinidaEvent;
import br.onemapas.container.api.eventos.TransformacaoEvent;
import br.onemapas.container.interno.ComandoRaca;
import br.onemapas.container.interno.ItensRaca;
import br.onemapas.container.interno.MenuRacas;
import br.onemapas.container.interno.Ouvintes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * One Mapas Official Mods Container.
 * Nucleo obrigatorio que interliga os mods de racas.
 */
public final class OneMapasContainer extends JavaPlugin implements OneMapasApi {

    private static OneMapasContainer instancia;

    private final Map<String, Raca> racas = new LinkedHashMap<>();
    private final Map<String, Plugin> donos = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    private ItensRaca itens;
    private NamespacedKey chaveRaca;
    private NamespacedKey chaveTransformado;
    private NamespacedKey chaveModificador;

    /** Ponto de entrada para os mods de raca. */
    public static OneMapasApi api() {
        if (instancia == null) {
            throw new IllegalStateException("One Mapas Official Mods Container nao esta carregado!");
        }
        return instancia;
    }

    public static OneMapasContainer plugin() { return instancia; }

    @Override
    public void onEnable() {
        instancia = this;
        saveDefaultConfig();
        chaveRaca = new NamespacedKey(this, "raca");
        chaveTransformado = new NamespacedKey(this, "transformado");
        chaveModificador = new NamespacedKey(this, "raca_bonus");

        Ouvintes ouvintes = new Ouvintes(this);
        getServer().getPluginManager().registerEvents(ouvintes, this);
        getServer().getPluginManager().registerEvents(new MenuRacas.Ouvinte(this), this);
        itens = new ItensRaca(this);
        getServer().getPluginManager().registerEvents(itens, this);

        PluginCommand cmd = getCommand("raca");
        if (cmd != null) {
            ComandoRaca c = new ComandoRaca(this);
            cmd.setExecutor(c);
            cmd.setTabCompleter(c);
        }

        // tick de 1 segundo
        getServer().getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
        getLogger().info("One Mapas Official Mods Container ativo. Aguardando mods de racas...");
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            limparAtributos(p);
        }
        instancia = null;
    }

    // ================= API =================

    @Override
    public void registrar(Plugin dono, Raca raca) {
        racas.put(raca.id(), raca);
        donos.put(raca.id(), dono);
        getLogger().info("Raca registrada: " + raca.nome() + " (" + raca.id() + ") por " + dono.getName());
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (raca.id().equals(idRaca(p))) aplicarAtributos(p);
        }
    }

    @Override
    public void desregistrar(String id) {
        Raca r = racas.remove(id);
        donos.remove(id);
        if (r == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (id.equals(idRaca(p))) {
                limparAtributos(p);
                ajustarVoo(p, false);
            }
        }
    }

    @Override
    public Optional<Raca> raca(String id) {
        return Optional.ofNullable(id == null ? null : racas.get(id.toLowerCase()));
    }

    @Override
    public Collection<Raca> racas() {
        return Collections.unmodifiableCollection(racas.values());
    }

    public String idRaca(Player p) {
        return p.getPersistentDataContainer().get(chaveRaca, PersistentDataType.STRING);
    }

    @Override
    public Optional<Raca> racaDe(Player p) {
        return raca(idRaca(p));
    }

    @Override
    public boolean transformado(Player p) {
        Byte b = p.getPersistentDataContainer().get(chaveTransformado, PersistentDataType.BYTE);
        return b != null && b == 1;
    }

    private void marcarTransformado(Player p, boolean v) {
        p.getPersistentDataContainer().set(chaveTransformado, PersistentDataType.BYTE, (byte) (v ? 1 : 0));
    }

    @Override
    public boolean definirRaca(Player p, Raca nova) {
        Raca anterior = racaDe(p).orElse(null);
        RacaDefinidaEvent ev = new RacaDefinidaEvent(p, anterior, nova);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) return false;

        if (anterior != null && transformado(p)) anterior.aoDestransformar(p);
        marcarTransformado(p, false);
        if (nova == null) {
            p.getPersistentDataContainer().remove(chaveRaca);
            p.sendMessage(Component.text("Voce nao pertence mais a nenhuma raca.", NamedTextColor.GRAY));
        } else {
            p.getPersistentDataContainer().set(chaveRaca, PersistentDataType.STRING, nova.id());
            p.sendMessage(Component.text("Agora voce e um(a) ", NamedTextColor.GOLD)
                    .append(Component.text(nova.nome(), nova.cor()))
                    .append(Component.text("! Use o Amuleto de Transformacao (ou Agache + F) para: " + nova.nomeTransformacao(), NamedTextColor.GOLD)));
            p.getWorld().playSound(p.getLocation(), "entity.player.levelup", 1f, 1f);
            p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.2);
        }
        aplicarAtributos(p);
        return true;
    }

    @Override
    public boolean transformar(Player p, boolean transformar, boolean forcado) {
        Raca r = racaDe(p).orElse(null);
        if (r == null || transformado(p) == transformar) return false;
        if (!forcado) {
            long agora = System.currentTimeMillis();
            long espera = getConfig().getLong("cooldown-transformacao", 5) * 1000L;
            Long ultimo = cooldowns.get(p.getUniqueId());
            if (ultimo != null && agora - ultimo < espera) {
                long falta = (espera - (agora - ultimo) + 999) / 1000;
                p.sendActionBar(Component.text("Aguarde " + falta + "s para transformar de novo.", NamedTextColor.RED));
                return false;
            }
            if (transformar) {
                String motivo = r.podeTransformar(p);
                if (motivo != null) {
                    p.sendActionBar(Component.text(motivo, NamedTextColor.RED));
                    return false;
                }
            }
            cooldowns.put(p.getUniqueId(), agora);
        }
        TransformacaoEvent ev = new TransformacaoEvent(p, r, transformar, forcado);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) return false;

        marcarTransformado(p, transformar);
        aplicarAtributos(p);
        p.getWorld().spawnParticle(Particle.LARGE_SMOKE, p.getLocation().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0.03);
        if (transformar) {
            r.aoTransformar(p);
            p.showTitle(net.kyori.adventure.title.Title.title(
                    Component.text(r.nomeTransformacao(), r.cor()),
                    Component.text(r.nome(), NamedTextColor.GRAY)));
        } else {
            r.aoDestransformar(p);
            p.sendActionBar(Component.text("Voce voltou a forma normal.", NamedTextColor.GRAY));
        }
        return true;
    }

    // ================= interno =================

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Raca r = racaDe(p).orElse(null);
            if (r == null || p.isDead()) continue;
            if (!r.permitida(p)) {
                // perdeu a permissao (ex.: deixou de ser operador)
                p.sendMessage(Component.text("Voce perdeu a permissao para ser " + r.nome() + ".", NamedTextColor.RED));
                definirRaca(p, null);
                continue;
            }
            boolean t = transformado(p);
            if (!t && r.transformacaoForcada(p)) {
                transformar(p, true, true);
                t = true;
            } else if (t && r.destransformacaoForcada(p)) {
                transformar(p, false, true);
                t = false;
            }
            try {
                r.tick(p, t);
            } catch (Throwable ex) {
                getLogger().warning("Erro no tick da raca " + r.id() + ": " + ex);
            }
        }
    }

    /** Remove todos os bonus do Container e aplica os da raca/forma atual. */
    public void aplicarAtributos(Player p) {
        limparAtributos(p);
        Raca r = racaDe(p).orElse(null);
        if (r == null) {
            ajustarVoo(p, false);
            return;
        }
        boolean t = transformado(p);
        Map<String, Double> bonus = new HashMap<>(r.atributos(t));
        double escala = r.escala(t);
        if (escala != 1.0) bonus.merge("scale", escala - 1.0, Double::sum);
        for (Map.Entry<String, Double> e : bonus.entrySet()) {
            Attribute a = Raca.atributo(e.getKey());
            if (a == null) continue; // atributo nao existe nesta versao do servidor
            AttributeInstance inst = p.getAttribute(a);
            if (inst == null || e.getValue() == 0) continue;
            inst.addModifier(new AttributeModifier(chaveModificador, e.getValue(),
                    AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        }
        Attribute maxVida = Raca.atributo("max_health");
        AttributeInstance vida = maxVida == null ? null : p.getAttribute(maxVida);
        if (vida != null && p.getHealth() > vida.getValue()) p.setHealth(vida.getValue());
        ajustarVoo(p, r.podeVoar(t));
    }

    public void limparAtributos(Player p) {
        List<Attribute> todos = new ArrayList<>();
        Registry.ATTRIBUTE.forEach(todos::add);
        for (Attribute a : todos) {
            AttributeInstance inst = p.getAttribute(a);
            if (inst != null) inst.removeModifier(chaveModificador);
        }
    }

    private void ajustarVoo(Player p, boolean pode) {
        GameMode gm = p.getGameMode();
        if (gm != GameMode.SURVIVAL && gm != GameMode.ADVENTURE) return;
        if (pode) {
            p.setAllowFlight(true);
        } else if (p.getAllowFlight()) {
            p.setFlying(false);
            p.setAllowFlight(false);
        }
    }

    public Plugin donoDe(String id) { return donos.get(id); }

    public ItensRaca itens() { return itens; }

    public void limparCooldown(UUID id) { cooldowns.remove(id); }
}
