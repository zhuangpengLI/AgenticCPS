import 'axios'

declare module 'axios' {
  interface AxiosRequestConfig<D = any> {
    /** Suppress the global toast when a business page renders its own error. */
    showErrorMessage?: boolean
  }
}
