package dev.qiopackager.qio;

import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.api.inventory.qio.IQIOFrequency;
import mekanism.common.content.qio.QIOFrequency;
import org.jetbrains.annotations.Nullable;

/**
 * Small helper for safely obtaining the active QIO frequency of a component.
 */
public final class QIOAccess {
    private QIOAccess() {
    }

    /**
     * @return the selected, valid QIO frequency, or {@code null} if this component
     * has no frequency or the frequency is no longer active.
     */
    @Nullable
    public static QIOFrequency getFrequency(@Nullable IQIOComponent component) {
        if (component == null) {
            return null;
        }
        IQIOFrequency frequency = component.getQIOFrequency();
        if (frequency instanceof QIOFrequency qio && qio.isValid() && !qio.isRemoved()) {
            return qio;
        }
        return null;
    }
}