import { service } from './service'

import { config } from './config'
import {
  cancelAllRequest,
  cancelRequest,
  hasCallerCancellation,
  runCancellableRequest
} from './requestCancellation'

const { default_headers } = config

const request = (option: any) => {
  const { headersType, headers, requestKey, ...otherOption } = option
  const send = (signal?: AbortSignal) =>
    service({
      ...otherOption,
      ...(signal ? { signal } : {}),
      headers: {
        'Content-Type': headersType || default_headers,
        ...headers
      }
    })
  return hasCallerCancellation(option)
    ? send()
    : runCancellableRequest(requestKey ?? option.url, send)
}
export default {
  get: async <T = any>(option: any) => {
    const res = await request({ method: 'GET', ...option })
    return res.data as unknown as T
  },
  post: async <T = any>(option: any) => {
    const res = await request({ method: 'POST', ...option })
    return res.data as unknown as T
  },
  postOriginal: async (option: any) => {
    const res = await request({ method: 'POST', ...option })
    return res
  },
  delete: async <T = any>(option: any) => {
    const res = await request({ method: 'DELETE', ...option })
    return res.data as unknown as T
  },
  put: async <T = any>(option: any) => {
    const res = await request({ method: 'PUT', ...option })
    return res.data as unknown as T
  },
  download: async <T = any>(option: any) => {
    const res = await request({ method: 'GET', responseType: 'blob', ...option })
    return res as unknown as Promise<T>
  },
  upload: async <T = any>(option: any) => {
    option.headersType = 'multipart/form-data'
    const res = await request({ method: 'POST', ...option })
    return res as unknown as Promise<T>
  },
  cancelRequest,
  cancelAllRequest
}
