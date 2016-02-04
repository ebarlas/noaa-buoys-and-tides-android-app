package barlas.noaa.buoy;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

public class BuoyRule implements Serializable {

    @NonNull
    private final String name;
    @NonNull
    private final List<BuoyExpression> expressions;
    @NonNull
    private final Set<String> buoyIds;
    private final boolean enabled;
    @Nullable
    private final String sound;

    public BuoyRule(@NonNull String name, @NonNull List<BuoyExpression> expressions, @NonNull Set<String> buoyIds, boolean enabled, @Nullable String sound) {
        this.name = name;
        this.expressions = expressions;
        this.buoyIds = buoyIds;
        this.enabled = enabled;
        this.sound = sound;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public List<BuoyExpression> getExpressions() {
        return expressions;
    }

    @NonNull
    public Set<String> getBuoyIds() {
        return buoyIds;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Nullable
    public String getSound() {
        return sound;
    }

    public boolean evaluate(@NonNull List<BuoyObservation> observations) {
        for (BuoyExpression expression : expressions) {
            if (!expression.evaluate(observations)) {
                return false;
            }
        }

        return true;
    }

}
