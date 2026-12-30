package com.guicedee.activitymaster.fsdm.client.services.systems;

import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.security.ISecurityToken;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems;
import java.util.UUID;
import org.jspecify.annotations.NonNull;

/**
 * Lifecycle context for provisioning a system and its taxonomy.
 *
 * @param system the provisioned system
 * @param identity the token granted direct read access to the taxonomy
 * @param activityMasterSystem the enterprise's ActivityMaster system
 * @param activityMasterIdentity bootstrap credential for provisioning only
 */
public record SystemProvisioningContext(
        @NonNull ISystems<?, ?> system,
        @NonNull ISecurityToken<?, ?> identity,
        @NonNull ISystems<?, ?> activityMasterSystem,
        @NonNull UUID activityMasterIdentity) {}
