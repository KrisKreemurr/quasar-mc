package net.neoforged.neoforge.data.event;

import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record DatapackRegistrySets<T>(T worldAndDimension, T reloadable) {
}
