import axios from 'axios'
import { ElMessage } from 'element-plus'

export interface UserVO {
  id: number
  username: string
  phone: string
  email?: string
  avatar?: string
  campus?: string
  college?: string
  studentNo?: string
  realName?: string
  verified: boolean
  role: string
  creditScore: number
  status: number
  createdAt?: string
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

export interface Category { id: number; name: string; icon: string; sort: number; status: number }
export interface Carousel { id: number; title: string; imageUrl: string; linkUrl?: string; sort: number; status: number }

export interface GoodsVO {
  id: number
  title: string
  description?: string
  price: number
  originalPrice?: number
  categoryId: number
  categoryName: string
  campus: string
  conditionLevel: string
  stock: number
  coverUrl?: string
  images: string[]
  sellerId: number
  sellerName: string
  sellerAvatar?: string
  sellerVerified: boolean
  sellerCredit: number
  viewCount: number
  favoriteCount: number
  status: string
  favorited: boolean
  createdAt?: string
}

export interface CommentVO { id: number; userId: number; username: string; avatar?: string; content: string; createdAt?: string }
export interface ReviewVO {
  id: number; orderId: number; goodsId: number; reviewerId: number; reviewerName: string;
  revieweeId: number; revieweeName: string; rating: number; content?: string; createdAt?: string
}

export interface WantedVO {
  id: number; userId: number; username: string; avatar?: string; userCampus?: string; userVerified: boolean;
  title: string; description?: string; budgetMin?: number; budgetMax?: number;
  categoryId?: number; categoryName?: string; campus: string; status: string;
  replyCount: number; createdAt?: string; replies?: ReplyVO[]
}
export interface ReplyVO {
  id: number; wantedId: number; userId: number; username: string; avatar?: string; userVerified: boolean;
  content: string; offeredPrice?: number; status: string; createdAt?: string
}

export interface OrderVO {
  id: number; orderNo: string; goodsId: number; goodsTitle: string; goodsCover?: string;
  buyerId: number; buyerName: string; sellerId: number; sellerName: string;
  amount: number; campus?: string; pickupLocation?: string; remark?: string; status: string;
  paidAt?: string; shippedAt?: string; completedAt?: string; cancelledAt?: string; createdAt?: string; reviewed: boolean
}

export interface StatsVO {
  userCount: number; goodsCount: number; orderCount: number; wantedCount: number; pendingReportCount: number;
  orderStatus: Record<string, number>; categoryGoods: { name: string; value: number }[]
}

const http = axios.create({ baseURL: '/', timeout: 15000 })

http.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('anli_token')
  if (token) {
    cfg.headers = cfg.headers || {}
    cfg.headers.Authorization = `Bearer ${token}`
  }
  return cfg
})

function handle401() {
  localStorage.removeItem('anli_token')
  localStorage.removeItem('anli_user')
  if (!location.hash.startsWith('#/login')) {
    location.hash = '#/login'
  }
}

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data
      if (body.code === 401) handle401()
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || 'fail'))
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    const msg = err.response?.data?.message || '网络异常，请稍后再试'
    if (status === 401) handle401()
    ElMessage.error(msg)
    return Promise.reject(err)
  }
)

export const authApi = {
  login: (data: { account: string; password: string }) =>
    http.post<any, { token: string; user: UserVO }>('/api/auth/login', data),
  register: (data: any) => http.post<any, { token: string; user: UserVO }>('/api/auth/register', data),
  logout: () => http.post<any, void>('/api/auth/logout'),
  me: () => http.get<any, UserVO>('/api/users/me'),
  updateMe: (data: any) => http.put<any, UserVO>('/api/users/me', data),
  myGoods: () => http.get<any, GoodsVO[]>('/api/users/me/goods'),
  myFavorites: () => http.get<any, GoodsVO[]>('/api/users/me/favorites'),
  myWanted: () => http.get<any, WantedVO[]>('/api/users/me/wanted')
}

export const metaApi = {
  categories: () => http.get<any, Category[]>('/api/categories'),
  carousel: () => http.get<any, Carousel[]>('/api/carousel')
}

export const goodsApi = {
  page: (params: any) => http.get<any, PageResult<GoodsVO>>('/api/goods', { params }),
  hot: (limit = 8) => http.get<any, GoodsVO[]>('/api/goods/hot', { params: { limit } }),
  detail: (id: number | string) => http.get<any, GoodsVO>(`/api/goods/${id}`),
  create: (data: any) => http.post<any, number>('/api/goods', data),
  update: (id: number | string, data: any) => http.put<any, void>(`/api/goods/${id}`, data),
  remove: (id: number) => http.delete<any, void>(`/api/goods/${id}`),
  favorite: (id: number) => http.post<any, void>(`/api/goods/${id}/favorite`),
  unfavorite: (id: number) => http.delete<any, void>(`/api/goods/${id}/favorite`),
  comments: (id: number | string) => http.get<any, CommentVO[]>(`/api/goods/${id}/comments`),
  addComment: (id: number | string, content: string) => http.post<any, CommentVO>(`/api/goods/${id}/comments`, { content }),
  reviews: (id: number | string) => http.get<any, ReviewVO[]>(`/api/goods/${id}/reviews`),
  report: (id: number, data: any) => http.post<any, void>(`/api/goods/${id}/report`, data)
}

export const wantedApi = {
  page: (params: any) => http.get<any, PageResult<WantedVO>>('/api/wanted', { params }),
  detail: (id: number | string) => http.get<any, WantedVO>(`/api/wanted/${id}`),
  create: (data: any) => http.post<any, number>('/api/wanted', data),
  reply: (id: number | string, data: any) => http.post<any, ReplyVO>(`/api/wanted/${id}/replies`, data),
  accept: (replyId: number) => http.post<any, void>(`/api/wanted/replies/${replyId}/accept`),
  close: (id: number) => http.post<any, void>(`/api/wanted/${id}/close`)
}

export const orderApi = {
  create: (data: any) => http.post<any, OrderVO>('/api/orders', data),
  list: (role: string, status?: string) => http.get<any, OrderVO[]>('/api/orders', { params: { role, status } }),
  detail: (id: number) => http.get<any, OrderVO>(`/api/orders/${id}`),
  pay: (id: number) => http.post<any, OrderVO>(`/api/orders/${id}/pay`),
  ship: (id: number) => http.post<any, OrderVO>(`/api/orders/${id}/ship`),
  confirm: (id: number) => http.post<any, OrderVO>(`/api/orders/${id}/confirm`),
  cancel: (id: number) => http.post<any, OrderVO>(`/api/orders/${id}/cancel`),
  review: (id: number, data: any) => http.post<any, ReviewVO>(`/api/orders/${id}/review`, data)
}

export const adminApi = {
  stats: () => http.get<any, StatsVO>('/api/admin/stats'),
  users: (params: any) => http.get<any, PageResult<UserVO>>('/api/admin/users', { params }),
  updateUserStatus: (id: number, status: number) => http.put<any, void>(`/api/admin/users/${id}/status`, { status }),
  goods: (params: any) => http.get<any, PageResult<GoodsVO>>('/api/admin/goods', { params }),
  updateGoodsStatus: (id: number, status: string) => http.put<any, void>(`/api/admin/goods/${id}/status`, { status }),
  reports: (params: any) => http.get<any, PageResult<any>>('/api/admin/reports', { params }),
  handleReport: (id: number, data: any) => http.put<any, void>(`/api/admin/reports/${id}/handle`, data),
  carousel: () => http.get<any, Carousel[]>('/api/admin/carousel'),
  addCarousel: (data: any) => http.post<any, number>('/api/admin/carousel', data),
  updateCarousel: (id: number, data: any) => http.put<any, void>(`/api/admin/carousel/${id}`, data),
  deleteCarousel: (id: number) => http.delete<any, void>(`/api/admin/carousel/${id}`)
}

export const uploadApi = {
  upload: (file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return http.post<any, { url: string }>('/api/files/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export default http
