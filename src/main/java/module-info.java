import com.guicedee.activitymaster.fsdm.client.services.ConsoleLogActivityMasterProgressMaster;
import com.guicedee.activitymaster.fsdm.client.services.events.IOnCreateUser;
import com.guicedee.activitymaster.fsdm.client.services.events.IOnExpireUser;
import com.guicedee.activitymaster.fsdm.client.services.systems.IActivityMasterProgressMonitor;
import com.guicedee.activitymaster.fsdm.client.services.systems.IMasterSystem;
import com.guicedee.client.services.config.IGuiceScanModuleInclusions;

module com.guicedee.activitymaster.fsdm.client {
    exports com.guicedee.activitymaster.fsdm.client;
    exports com.guicedee.activitymaster.fsdm.client.services.administration;
    exports com.guicedee.activitymaster.fsdm.client.services.events;
    exports com.guicedee.activitymaster.fsdm.client.services.capabilities;
    exports com.guicedee.activitymaster.fsdm.client.services.systems;
    exports com.guicedee.activitymaster.fsdm.client.services.deserializers;
    exports com.guicedee.activitymaster.fsdm.client.services.classifications;
    exports com.guicedee.activitymaster.fsdm.client.services.classifications.address;
    exports com.guicedee.activitymaster.fsdm.client.services.builders;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.activeflag;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.classifications;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems;
    exports com.guicedee.activitymaster.fsdm.client.services;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.resourceitem;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.security;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.products;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.address;
    exports com.guicedee.activitymaster.fsdm.client.services.dto;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.geography;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.rules;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party;
    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.events;
    exports com.guicedee.activitymaster.fsdm.client.services.classifications.types;
    exports com.guicedee.activitymaster.fsdm.client.services.capabilities.contains;
    exports com.guicedee.activitymaster.fsdm.client.services.annotations;
    exports com.guicedee.activitymaster.fsdm.client.services.exceptions;
    exports com.guicedee.activitymaster.fsdm.client.implementations;

    opens com.guicedee.activitymaster.fsdm.client.services.builders.warehouse to
            com.guicedee.activitymaster.fsdm;

    requires transitive com.entityassist;
    requires static lombok;
    requires transitive jakarta.validation;
    requires transitive org.hibernate.validator;
    requires com.guicedee.rest.client;
    requires org.apache.logging.log4j.core;

    uses IMasterSystem;
    uses com.guicedee.activitymaster.fsdm.client.services.systems.IMasterPlugin;
    uses IOnCreateUser;
    uses IOnExpireUser;
    uses IActivityMasterProgressMonitor;

    provides com.guicedee.client.services.IGuiceDiscovery with
            com.guicedee.activitymaster.fsdm.client.implementations.ActivityMasterClientDiscovery;
    provides IActivityMasterProgressMonitor with
            ConsoleLogActivityMasterProgressMaster;
    provides IGuiceScanModuleInclusions with
            com.guicedee.activitymaster.fsdm.client.implementations.ActivityMasterClientModuleInclusion;

    opens com.guicedee.activitymaster.fsdm.client.services.administration to
            com.google.guice;
    opens com.guicedee.activitymaster.fsdm.client.services.deserializers to
            com.google.guice,
            tools.jackson.databind;

    exports com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base;

    opens com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base to
            com.guicedee.activitymaster.fsdm;

    exports com.guicedee.activitymaster.fsdm.client.services.rest;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.arrangements;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.events;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.parties;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.resourceitems;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.products;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.classifications;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.rules;
    exports com.guicedee.activitymaster.fsdm.client.services.rest.security;

    opens com.guicedee.activitymaster.fsdm.client.services.rest to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.events to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.arrangements to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.resourceitems to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.rules to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.classifications to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;
    opens com.guicedee.activitymaster.fsdm.client.services.rest.security to
            com.google.guice,
            org.hibernate.orm.core,
            org.hibernate.reactive,
            com.entityassist,
            tools.jackson.databind,
            net.bytebuddy,
            com.guicedee.rest;

    exports com.guicedee.activitymaster.fsdm.client.services.cache;
}
