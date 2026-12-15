import { BrowserRouter } from 'react-router-dom'
import { AppRoutes } from '@/routes'
import { AuthProvider, ToastProvider } from '@/store'

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <AppRoutes />
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
