import { useCallback, useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import type { AdminPage } from '../api/adminApi'

interface PageRequestState<T> {
  loadPage: () => Promise<AdminPage<T>>
  refreshKey: number
  data: AdminPage<T> | null
  error: string
}

export default function usePagedAdminData<T>(loadPage: () => Promise<AdminPage<T>>) {
  const [requestState, setRequestState] = useState<PageRequestState<T> | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  const refresh = useCallback(() => setRefreshKey((key) => key + 1), [])

  useEffect(() => {
    let active = true
    loadPage().then((result) => {
      if (active) setRequestState({ loadPage, refreshKey, data: result, error: '' })
    }).catch((requestError: unknown) => {
      if (active) {
        setRequestState({
          loadPage,
          refreshKey,
          data: null,
          error: getErrorMessage(requestError, 'Unable to load records.'),
        })
      }
    })
    return () => { active = false }
  }, [loadPage, refreshKey])

  const isCurrent = requestState?.loadPage === loadPage && requestState.refreshKey === refreshKey
  return {
    data: isCurrent ? requestState.data : null,
    loading: !isCurrent,
    error: isCurrent ? requestState.error : '',
    refresh,
  }
}
