package luominai.seismic.client.datagen;

import luominai.seismic.blocks.SeismicBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class SeismicEnglishLangProvider extends FabricLanguageProvider {

    public SeismicEnglishLangProvider(FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        // Specifying en_us is optional, as it's the default language code
        super(dataOutput, "en_us", registryLookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider holderLookup, TranslationBuilder translationBuilder) {
        translationBuilder.add(SeismicBlocks.CALIBRATED_SCULK_SHRIEKER, "Calibrated Sculk Shrieker");
        translationBuilder.addCreativeModeTab(SeismicBlocks.SEISMIC_TAB_KEY, "Seismic");
    }
}
