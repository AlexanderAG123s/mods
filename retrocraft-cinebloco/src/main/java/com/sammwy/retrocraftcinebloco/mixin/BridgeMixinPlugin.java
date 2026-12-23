package com.sammwy.retrocraftcinebloco.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Safely enables optional MobileNetworks compatibility mixins ONLY when MobileNetworks is installed.
 */
public class BridgeMixinPlugin implements IMixinConfigPlugin {

    private boolean hasMobileNetworks;

    @Override
    public void onLoad(String mixinPackage) {
        try {
            hasMobileNetworks = getClass().getClassLoader().getResource("com/nathan/mobilenetworks/calls/PhoneVoicePlugin.class") != null;
        } catch (Throwable t) {
            hasMobileNetworks = false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("PhoneVoicePluginMixin") || mixinClassName.endsWith("CallClientVoiceMixin")) {
            return hasMobileNetworks;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
