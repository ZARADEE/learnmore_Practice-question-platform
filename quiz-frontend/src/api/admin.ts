import request from '../utils/request'

export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

export interface Course {
  id: string
  name: string
  code?: string | null
  description: string
  questionCount: number
  status: string
}

export interface SaveCoursePayload {
  name: string
  code?: string
  description: string
  status: string
}

export interface UserItem {
  id: string
  username: string
  realName: string
  studentId?: string | null
  email: string
  role: 'ADMIN' | 'STUDENT'
  status: 'ACTIVE' | 'DISABLED'
  createdAt?: string
}

export interface SaveUserPayload {
  username: string
  password?: string
  realName: string
  studentId?: string
  email: string
  role: 'ADMIN' | 'STUDENT'
  status: 'ACTIVE' | 'DISABLED'
}

export interface QuestionOption {
  key: string
  content: string
}

export interface QuestionItem {
  id: string
  courseId: string
  type: 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'FILL_BLANK' | 'SHORT_ANSWER'
  difficulty: 'EASY' | 'MEDIUM' | 'HARD'
  score: number
  content: string
  options: QuestionOption[]
  answer: string
  answerAnalysis: string
  tags: string[]
  createTime?: string
}

export interface SaveQuestionPayload {
  courseId: string
  type: QuestionItem['type']
  difficulty: QuestionItem['difficulty']
  score: number
  content: string
  options: QuestionOption[]
  answer: string
  answerAnalysis: string
  tags: string[]
}

export interface ImportQuestionPayload {
  courseId: string
  questions: SaveQuestionPayload[]
}

export interface ImportQuestionResult {
  total: number
  success: number
  failed: number
  errors: string[]
}

export interface ExamSection {
  type: QuestionItem['type']
  count: number
  scorePerQuestion: number
}

export interface ExamItem {
  id: string
  name: string
  courseId: string
  courseName: string
  totalScore: number
  duration: number
  questionCount: number
  status: 'DRAFT' | 'PUBLISHED' | 'COMPLETED'
  sections: ExamSection[]
}

export interface ExamQuestionDetail {
  questionId: string
  sortOrder: number
  type: QuestionItem['type']
  difficulty: QuestionItem['difficulty']
  score: number
  content: string
  options: QuestionOption[]
  answer?: string
  answerAnalysis?: string
  tags: string[]
  studentAnswer?: string
  correct?: boolean
  awardedScore?: number
}

export interface ExamDetail extends ExamItem {
  generationMode: 'AUTO' | 'MANUAL'
  questions: ExamQuestionDetail[]
}

export interface KnowledgePointStats {
  knowledgePoint: string
  questionCount: number
  attemptedCount: number
  correctCount: number
  masteryRate: number
  masteryLevel: string
}

export interface RankingEntry {
  rank: number
  userId: string
  username: string
  realName: string
  score: number
  highlighted: boolean
}

export interface RankingBoard {
  type: 'practice' | 'exam'
  currentUserRank: number | null
  currentUserScore: number | null
  entries: RankingEntry[]
}

export interface QuestionAnalysis {
  questionId: string
  content: string
  type: QuestionItem['type']
  difficulty: number
  score: number
  answeredCount: number
  correctCount: number
  correctRate: number
  averageScore: number
  discrimination: string
}

export interface ExamAnalysis {
  examId: string
  examName: string
  courseName: string
  totalStudents: number
  submittedCount: number
  gradedCount: number
  averageScore: number
  highestScore: number
  lowestScore: number
  passRate: number
  scoreDistribution: Record<string, number>
  questionAnalyses: QuestionAnalysis[]
  knowledgePointStats: Record<string, KnowledgePointStats>
}

export interface SaveExamPayload {
  name: string
  courseId: string
  duration: number
  sections: ExamSection[]
}

export interface GenerateExamPayload {
  name: string
  courseId: string
  difficultyRatio: number
  totalQuestions: number
  totalScore: number
  duration: number
  sections: ExamSection[]
}

export function listCourses(keyword?: string) {
  return request.get<any, ApiEnvelope<Course[]>>('/api/courses', {
    params: { keyword: keyword || undefined },
  })
}

export function createCourse(data: SaveCoursePayload) {
  return request.post<any, ApiEnvelope<Course>>('/api/courses', data)
}

export function updateCourse(id: string, data: SaveCoursePayload) {
  return request.put<any, ApiEnvelope<Course>>(`/api/courses/${id}`, data)
}

export function deleteCourse(id: string) {
  return request.delete<any, ApiEnvelope<null>>(`/api/courses/${id}`)
}

export function countCourses() {
  return request.get<any, ApiEnvelope<number>>('/api/courses/count')
}

export function listUsers(keyword?: string, role?: string) {
  return request.get<any, ApiEnvelope<UserItem[]>>('/api/users', {
    params: {
      keyword: keyword || undefined,
      role: role || undefined,
    },
  })
}

export function createUser(data: SaveUserPayload) {
  return request.post<any, ApiEnvelope<UserItem>>('/api/users', data)
}

export function updateUser(id: string, data: Omit<SaveUserPayload, 'password'>) {
  return request.put<any, ApiEnvelope<UserItem>>(`/api/users/${id}`, data)
}

export function updateUserStatus(id: string, status: SaveUserPayload['status']) {
  return request.put<any, ApiEnvelope<UserItem>>(`/api/users/${id}/status`, { status })
}

export function countUsers() {
  return request.get<any, ApiEnvelope<number>>('/api/users/count')
}

export function listQuestions(params: {
  courseId?: string
  type?: string
  difficulty?: string
  keyword?: string
}) {
  return request.get<any, ApiEnvelope<QuestionItem[]>>('/api/admin/questions', {
    params,
  })
}

export function createQuestion(data: SaveQuestionPayload) {
  return request.post<any, ApiEnvelope<QuestionItem>>('/api/admin/questions', data)
}

export function updateQuestion(id: string, data: SaveQuestionPayload) {
  return request.put<any, ApiEnvelope<QuestionItem>>(`/api/admin/questions/${id}`, data)
}

export function deleteQuestion(id: string) {
  return request.delete<any, ApiEnvelope<null>>(`/api/admin/questions/${id}`)
}

export function importQuestions(data: ImportQuestionPayload) {
  return request.post<any, ApiEnvelope<ImportQuestionResult>>('/api/admin/questions/import', data)
}

export function countQuestions() {
  return request.get<any, ApiEnvelope<number>>('/api/admin/questions/count')
}

export function listExams(keyword?: string) {
  return request.get<any, ApiEnvelope<ExamItem[]>>('/api/exams', {
    params: { keyword: keyword || undefined },
  })
}

export function getExamDetail(id: string) {
  return request.get<any, ApiEnvelope<ExamDetail>>(`/api/exams/${id}`)
}

export function createExam(data: SaveExamPayload) {
  return request.post<any, ApiEnvelope<ExamItem>>('/api/exams', data)
}

export function updateExam(id: string, data: SaveExamPayload) {
  return request.put<any, ApiEnvelope<ExamItem>>(`/api/exams/${id}`, data)
}

export function publishExam(id: string) {
  return request.put<any, ApiEnvelope<ExamItem>>(`/api/exams/${id}/publish`)
}

export function generateExam(data: GenerateExamPayload) {
  return request.post<any, ApiEnvelope<ExamItem>>('/api/exams/generate', data)
}

export function deleteExam(id: string) {
  return request.delete<any, ApiEnvelope<null>>(`/api/exams/${id}`)
}

export function countExams() {
  return request.get<any, ApiEnvelope<number>>('/api/exams/count')
}

export function getExamAnalysis(examId: string) {
  return request.get<any, ApiEnvelope<ExamAnalysis>>(`/api/analytics/exam/${examId}/analysis`)
}

export function getPracticeRanking(limit = 5) {
  return request.get<any, ApiEnvelope<RankingBoard>>('/api/analytics/rankings/practice', {
    params: { limit },
  })
}

export function getExamRanking(limit = 5) {
  return request.get<any, ApiEnvelope<RankingBoard>>('/api/analytics/rankings/exam', {
    params: { limit },
  })
}
