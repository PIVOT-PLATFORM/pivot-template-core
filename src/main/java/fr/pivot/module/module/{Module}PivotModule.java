package fr.pivot.{module}.module;

import fr.pivot.core.modules.PivotModule;
import fr.pivot.core.tenant.TenantContext;
import org.springframework.stereotype.Component;

/**
 * Registers this module in the pivot-core-starter module registry.
 * Replace {Module} with your module name (e.g. Collaboratif, Pilotage, Agilite).
 * Replace {module} with the lowercase form (e.g. collaboratif, pilotage, agilite).
 */
@Component
public class {Module}PivotModule implements PivotModule {

    @Override
    public String getId() {
        return "{module}";
    }

    @Override
    public String getName() {
        return "{Module}";
    }

    @Override
    public String getVersion() {
        return "0.1.0";
    }

    @Override
    public boolean isEnabled(TenantContext ctx) {
        return true;
    }
}
