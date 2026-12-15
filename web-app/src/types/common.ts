export interface ApiResponse<T = unknown> {
  success: boolean
  message?: string
  data?: T
}

export interface NotificationItem {
  id: number | string
  user_id?: number
  title: string
  description: string
  section_header?: string
  time_ago: string
  is_unread: boolean
}

export interface NotificationSection {
  header: string
  items: NotificationItem[]
}
