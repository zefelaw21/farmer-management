import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { OfflineContext } from './contextObjects';
import { apiRequest } from '../services/apiClient';
import { syncApi } from '../services/api';
import {
  enqueueOfflineOperation,
  listOfflineOperations,
  removeOfflineOperation,
  updateOfflineOperation,
} from '../utils/offlineDb';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';

export function OfflineProvider({ children }) {
  const { user, isAuthenticated, hasAnyRole } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();
  const [isOnline, setIsOnline] = useState(() => (typeof navigator !== 'undefined' ? navigator.onLine : true));
  const [operations, setOperations] = useState([]);
  const [syncing, setSyncing] = useState(false);
  const syncingRef = useRef(false);
  const autoSyncBlockedRef = useRef(false);
  const currentUserId = user?.userId || null;

  const refreshQueue = useCallback(async () => {
    try {
      const list = await listOfflineOperations(currentUserId);
      setOperations(list);
    } catch {
      setOperations([]);
    }
  }, [currentUserId]);

  useEffect(() => {
    let active = true;
    listOfflineOperations(currentUserId)
      .then((list) => { if (active) setOperations(list); })
      .catch(() => { if (active) setOperations([]); });
    return () => { active = false; };
  }, [currentUserId]);

  useEffect(() => {
    const onOnline = () => {
      autoSyncBlockedRef.current = false;
      setIsOnline(true);
    };
    const onOffline = () => setIsOnline(false);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  const syncSingleRecord = useCallback(async (item) => {
    let syncRecordId = item.backendSyncId;
    let deduplicated = false;
    if (!syncRecordId) {
      try {
        const queued = await syncApi.queue({
          deviceId: item.deviceId,
          operationType: item.operationType,
          entityName: item.entityName,
          entityId: item.clientEntityId,
          payload: item.payload,
        }, { suppressAuthRedirect: true });
        syncRecordId = queued.id;
        await updateOfflineOperation(item.localId, { backendSyncId: syncRecordId });
      } catch (err) {
        if (err.status === 401) {
          return { ok: false, abortedAuth: true, error: err };
        }
        if (err.status === 409) {
          // Record already queued on server; recover its ID if possible, then run domain API if not yet completed locally.
          deduplicated = true;
          const serverPending = await syncApi.listMyPending({ suppressAuthRedirect: true }).catch(() => []);
          const matched = Array.isArray(serverPending)
            ? serverPending.find((r) => r.operationType === item.operationType
              && r.entityName === item.entityName
              && r.entityId === item.clientEntityId)
            : null;
          if (matched?.id) {
            syncRecordId = matched.id;
            await updateOfflineOperation(item.localId, { backendSyncId: syncRecordId });
          }
        } else {
          throw err;
        }
      }
    }

    try {
      let result = null;
      if (!item.apiCompleted) {
        result = await apiRequest(item.endpoint, {
          method: item.method,
          body: item.payload,
          suppressAuthRedirect: true,
        });
        await updateOfflineOperation(item.localId, { apiCompleted: true });
      }
      await updateOfflineOperation(item.localId, {
        syncStatus: 'SYNCED',
        syncedAt: new Date().toISOString(),
        lastError: null,
      });
      if (syncRecordId) {
        await syncApi.updateStatus(
          syncRecordId,
          { status: 'SYNCED', errorMessage: null },
          { suppressAuthRedirect: true },
        ).catch(() => null);
      }
      return { ok: true, result, deduplicated };
    } catch (err) {
      if (err.status === 401) {
        return { ok: false, abortedAuth: true, error: err };
      }
      if (syncRecordId && !err.isNetworkError) {
        await syncApi.updateStatus(
          syncRecordId,
          { status: 'FAILED', errorMessage: err.message },
          { suppressAuthRedirect: true },
        ).catch(() => null);
      }
      await updateOfflineOperation(item.localId, {
        syncStatus: err.isNetworkError ? 'PENDING' : 'FAILED',
        retryCount: (item.retryCount || 0) + 1,
        lastError: err.message,
      });
      return { ok: false, error: err };
    }
  }, []);

  const syncAllPending = useCallback(async () => {
    if (!isOnline || !isAuthenticated || syncingRef.current) {
      return { synced: 0, failed: 0 };
    }
    if (!hasAnyRole('DA', 'SUPER_ADMIN')) {
      return { synced: 0, failed: 0 };
    }

    syncingRef.current = true;
    setSyncing(true);
    let synced = 0;
    let failed = 0;
    let abortedAuth = false;

    try {
      const all = await listOfflineOperations(currentUserId);
      const pending = [...all]
        .filter((item) => item.syncStatus === 'PENDING' || item.syncStatus === 'FAILED')
        .sort((a, b) => (a.createdAt || '').localeCompare(b.createdAt || ''));

      for (const item of pending) {
        try {
          const outcome = await syncSingleRecord(item);
          if (outcome.abortedAuth) {
            abortedAuth = true;
            break;
          }
          if (outcome.ok) {
            synced += 1;
          } else {
            failed += 1;
            if (outcome.error?.isNetworkError) {
              autoSyncBlockedRef.current = true;
              break;
            }
          }
        } catch (err) {
          if (err.status === 401) {
            abortedAuth = true;
            break;
          }
          failed += 1;
          await updateOfflineOperation(item.localId, {
            syncStatus: err.isNetworkError ? 'PENDING' : 'FAILED',
            retryCount: (item.retryCount || 0) + 1,
            lastError: err.message,
          });
          if (err.isNetworkError) {
            autoSyncBlockedRef.current = true;
            break;
          }
        }
      }
      await refreshQueue();
      if (abortedAuth) {
        toast.warning('Session expired during sync. Remaining records stay PENDING — sign in again to resume.');
      } else {
        if (synced > 0) {
          autoSyncBlockedRef.current = false;
          toast.success(`Synchronized ${synced} offline record(s).`);
        }
        if (failed > 0) {
          toast.warning(`${failed} offline record(s) failed to synchronize and remain queued.`);
        }
      }
    } finally {
      syncingRef.current = false;
      setSyncing(false);
    }
    return { synced, failed, abortedAuth };
  }, [currentUserId, hasAnyRole, isAuthenticated, isOnline, refreshQueue, syncSingleRecord, toast]);

  useEffect(() => {
    if (isOnline && isAuthenticated && !autoSyncBlockedRef.current && hasAnyRole('DA', 'SUPER_ADMIN')) {
      const hasPending = operations.some((op) => op.syncStatus === 'PENDING');
      if (hasPending) {
        const timer = setTimeout(() => {
          syncAllPending();
        }, 0);
        return () => clearTimeout(timer);
      }
    }
    return undefined;
  }, [isOnline, isAuthenticated, hasAnyRole, operations, syncAllPending]);

  const queueOrSend = useCallback(async ({
    operationType = 'CREATE',
    entityName,
    endpoint,
    method = 'POST',
    payload,
    summary,
    allowOffline = true,
  }) => {
    if (isOnline) {
      try {
        const data = await apiRequest(endpoint, { method, body: payload });
        autoSyncBlockedRef.current = false;
        return { queuedOffline: false, data };
      } catch (err) {
        if (!allowOffline || !err.isNetworkError) {
          throw err;
        }
        autoSyncBlockedRef.current = true;
      }
    }

    if (!allowOffline) {
      throw new Error('Cannot perform this action while offline.');
    }

    const record = await enqueueOfflineOperation({
      userId: currentUserId,
      operationType,
      entityName,
      endpoint,
      method,
      payload,
      summary,
    });
    await refreshQueue();
    toast.warning(t('savedOffline'));
    return { queuedOffline: true, record };
  }, [currentUserId, isOnline, refreshQueue, t, toast]);

  const retryOne = useCallback(async (localId) => {
    if (syncingRef.current) return;
    const all = await listOfflineOperations(currentUserId);
    const target = all.find((x) => x.localId === localId);
    if (!target) return;
    syncingRef.current = true;
    setSyncing(true);
    try {
      const res = await syncSingleRecord(target);
      await refreshQueue();
      if (res.ok) {
        autoSyncBlockedRef.current = false;
        toast.success('Record synchronized.');
      } else {
        toast.error(res.error?.message || 'Synchronization failed');
      }
    } catch (err) {
      await updateOfflineOperation(target.localId, {
        syncStatus: err.isNetworkError ? 'PENDING' : 'FAILED',
        retryCount: (target.retryCount || 0) + 1,
        lastError: err.message,
      }).catch(() => null);
      await refreshQueue();
      toast.error(err.message || 'Synchronization failed');
    } finally {
      syncingRef.current = false;
      setSyncing(false);
    }
  }, [currentUserId, refreshQueue, syncSingleRecord, toast]);

  const deleteLocalRecord = useCallback(async (localId) => {
    await removeOfflineOperation(localId);
    await refreshQueue();
  }, [refreshQueue]);

  const pendingCount = useMemo(
    () => operations.filter((op) => op.syncStatus === 'PENDING' || op.syncStatus === 'FAILED').length,
    [operations]
  );

  const value = useMemo(() => ({
    isOnline,
    operations,
    pendingCount,
    syncing,
    refreshQueue,
    queueOrSend,
    syncAllPending,
    retryOne,
    deleteLocalRecord,
  }), [isOnline, operations, pendingCount, syncing, refreshQueue, queueOrSend, syncAllPending, retryOne, deleteLocalRecord]);

  return <OfflineContext.Provider value={value}>{children}</OfflineContext.Provider>;
}
