package uz.tarmoqda.core.platform

import kotlinx.coroutines.flow.Flow

/**
 * Emits the device's network-reachability state, starting with the current value at the time of
 * collection. Used to trigger a resync of queued offline mutations as soon as the network comes
 * back, rather than waiting for the next app launch or manually-triggered sync.
 */
expect fun observeConnectivity(): Flow<Boolean>
