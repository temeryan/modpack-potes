package fr.survie.potes.client.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.survie.potes.SurviePotes;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Greffon JEI (CLIENT) : pages « Informations » lues dans assets/survie_potes/jei_infos.json
 * (écrit par outils/infos_jei.py) : { "fr_fr": { "mod:objet": ["ligne", …] }, "en_us": { … } }.
 * Langue du jeu si elle est dans le fichier, sinon fr_fr. Un objet absent du jeu est ignoré.
 * Cette classe n'est chargée QUE par JEI (annotation @JeiPlugin) : sans JEI, elle n'est jamais touchée.
 */
@JeiPlugin
public final class InfosJei implements IModPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "infos");
    private static final ResourceLocation FICHIER = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "jei_infos.json");

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        int pages = 0, absents = 0;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(FICHIER);
            if (res.isEmpty()) {
                SurviePotes.LOG.warn("Survie entre potes : {} introuvable, pas de pages d'information JEI", FICHIER);
                return;
            }
            JsonObject tout;
            try (Reader r = res.get().openAsReader()) {
                tout = JsonParser.parseReader(r).getAsJsonObject();
            }
            String langue = Minecraft.getInstance().getLanguageManager().getSelected();
            JsonObject infos = tout.has(langue) ? tout.getAsJsonObject(langue) : tout.getAsJsonObject("fr_fr");
            for (Map.Entry<String, JsonElement> e : infos.entrySet()) {
                ResourceLocation id = ResourceLocation.tryParse(e.getKey());
                Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                if (item == Items.AIR) { absents++; continue; }
                List<Component> lignes = new ArrayList<>();
                for (JsonElement l : e.getValue().getAsJsonArray()) lignes.add(Component.literal(l.getAsString()));
                reg.addIngredientInfo(item, lignes.toArray(Component[]::new));
                pages++;
            }
        } catch (Exception ex) {
            SurviePotes.LOG.error("Survie entre potes : lecture de {} impossible", FICHIER, ex);
        }
        SurviePotes.LOG.info("Survie entre potes : {} pages d'information JEI ({} objets absents du jeu ignorés)", pages, absents);
    }
}
