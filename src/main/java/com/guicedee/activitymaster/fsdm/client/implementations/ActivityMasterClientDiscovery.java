package com.guicedee.activitymaster.fsdm.client.implementations;

import com.guicedee.activitymaster.fsdm.client.services.rest.RestClients;
import com.guicedee.client.services.IGuiceDiscovery;
import java.util.Collection;
import java.util.List;

/** Registers the endpoint declarations for Guiced's SPI discovery mode. */
public final class ActivityMasterClientDiscovery implements IGuiceDiscovery<ActivityMasterClientDiscovery> {
    @Override
    public Collection<Class<?>> classes() {
        return List.of(RestClients.class);
    }
}
