package org.nia.niamod.managers;

import lombok.Getter;
import lombok.experimental.UtilityClass;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.features.*;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

@SuppressWarnings("unused")
@UtilityClass
public class FeatureManager {
    @Getter
    private static ResourceTickFeature resTickFeature;
    @Getter
    private static ChatEncryptionFeature chatEncryptionFeature;
    @Getter
    private static TerritoryBordersFeature territoryBordersFeature;
    @Getter
    private static WarTowerEHPFeature warTowerEHPFeature;
    @Getter
    private static ConsuTextFeature consuTextFeature;
    @Getter
    private static ShoutFilterFeature shoutFilterFeature;
    @Getter
    private static ViewModelTransformationFeature viewModelTransformationFeature;
    @Getter
    private static RadianceSyncFeature radianceSyncFeature;
    @Getter
    private static AutoStreamFeature autoStreamFeature;
    @Getter
    private static IgnoreFeature ignoreFeature;
    @Getter
    private static DefenseEstimatesFeature defenseEstimatesFeature;
    @Getter
    private static TerritoryRouteFlowFeature territoryRouteFlowFeature;
    @Getter
    private static TerritoryApiFeature territoryApiFeature;

    public static void init() {
        resTickFeature = new ResourceTickFeature();
        chatEncryptionFeature = new ChatEncryptionFeature();
        territoryBordersFeature = new TerritoryBordersFeature();
        warTowerEHPFeature = new WarTowerEHPFeature();
        consuTextFeature = new ConsuTextFeature();
        shoutFilterFeature = new ShoutFilterFeature();
        viewModelTransformationFeature = new ViewModelTransformationFeature();
        radianceSyncFeature = new RadianceSyncFeature();
        autoStreamFeature = new AutoStreamFeature();
        ignoreFeature = new IgnoreFeature();
        defenseEstimatesFeature = new DefenseEstimatesFeature();
        territoryRouteFlowFeature = new TerritoryRouteFlowFeature();
        territoryApiFeature = new TerritoryApiFeature();

        for (Feature feature : List.of(
                resTickFeature,
                chatEncryptionFeature,
                territoryBordersFeature,
                warTowerEHPFeature,
                consuTextFeature,
                shoutFilterFeature,
                viewModelTransformationFeature,
                radianceSyncFeature,
                autoStreamFeature,
                ignoreFeature,
                defenseEstimatesFeature,
                territoryRouteFlowFeature,
                territoryApiFeature
        )) {
            feature.runSafe("init", feature::init);
        }

        NyahConfig.onFeaturesInitialized();
    }

    public static Supplier<Boolean> featureEnabledGetter(Supplier<Feature> featureSupplier) {
        return () -> {
            Feature f = featureSupplier.get();
            return f != null && f.isEnabled();
        };
    }

    public static Consumer<Boolean> featureEnabledSetter(Supplier<Feature> featureSupplier) {
        return enabled -> {
            Feature f = featureSupplier.get();
            if (f != null)
                f.setEnabled(enabled);
        };
    }
}
