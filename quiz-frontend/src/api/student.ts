import request from '../utils/request'

export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

export type StudentDataSource = 'api' | 'demo'
export type PracticeMode = 'SEQUENTIAL' | 'RANDOM'

export interface StudentResult<T> {
  source: StudentDataSource
  data: T
}

export interface StudentCourse {
  id: string
  name: string
  code?: string | null
  description: string
  questionCount: number
  status: string
}

export interface QuestionOption {
  key: string
  content: string
}

export interface PracticeQuestion {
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
}

export interface PracticeProgress {
  totalAttempted: number
  totalCorrect: number
  accuracyRate: number
  streakCount: number
  bestStreak: number
  totalWrong: number
  todayCount: number
  completedCount: number
}

export interface LoadPracticeQuestionPayload {
  courseId: string
  mode: PracticeMode
  difficulty?: string
  tags?: string[]
}

export interface SubmitPracticePayload {
  courseId: string
  courseName?: string
  questionId: string
  answer: string
  mode: PracticeMode
}

export interface SubmitPracticeResult {
  isCorrect: boolean
  correctAnswer: string
  answerAnalysis: string
  progress: PracticeProgress
}

export interface WrongBookItem extends PracticeQuestion {
  courseName?: string
  studentAnswer: string
  wrongCount: number
  lastWrongAt: string
}

export interface ScoreRecord {
  id: string
  examId?: string
  examName: string
  courseName: string
  totalScore: number
  fullScore: number
  objectiveScore: number
  subjectiveScore: number
  accuracyRate: number
  status: 'GRADED' | 'SUBMITTED' | 'IN_PROGRESS'
  reviewAvailable: boolean
  submittedAt: string
}

export interface ExamReviewSection {
  type: PracticeQuestion['type']
  count: number
  scorePerQuestion: number
}

export interface ExamReviewQuestion {
  questionId: string
  sortOrder: number
  type: PracticeQuestion['type']
  difficulty: PracticeQuestion['difficulty']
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

export interface ScoreReview {
  id: string
  name: string
  courseId: string
  courseName: string
  totalScore: number
  duration: number
  questionCount: number
  status: string
  generationMode: 'AUTO' | 'MANUAL'
  sections: ExamReviewSection[]
  questions: ExamReviewQuestion[]
}

export interface ScoreTrend {
  examId?: string
  examName: string
  score: number
  fullScore: number
  submittedAt: string
}

export interface KnowledgePointStat {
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

export interface StudentReport {
  studentId: string
  studentName: string
  totalExams: number
  averageScore: number
  highestScore: number
  lowestScore: number
  passRate: number
  scoreTrends: ScoreTrend[]
  knowledgePoints: Record<string, KnowledgePointStat>
  weakKnowledgePoints: string[]
  strongKnowledgePoints: string[]
}

export interface StudentExamItem {
  id: string
  name: string
  courseId: string
  courseName: string
  totalScore: number
  duration: number
  questionCount: number
  status: string
  sections: ExamReviewSection[]
  submitted: boolean
  resultId?: string
  score?: number
  resultStatus?: ScoreRecord['status']
  submittedAt?: string
}

export interface StudentExamDetail extends ScoreReview {}

export interface SubmitExamPayload {
  examId: string
  answers: Record<string, string>
}

interface DemoProgressState {
  currentIndex: number
  attempted: number
  correct: number
  streak: number
  bestStreak: number
  todayCount: number
  completedIds: string[]
  activeQuestionId?: string
  activeQuestionMode?: PracticeMode
  activeQuestionSubmitted?: boolean
  activeQuestionCorrect?: boolean
}

interface DemoState {
  progressByCourse: Record<string, DemoProgressState>
  wrongBook: WrongBookItem[]
  scoreRecords: ScoreRecord[]
}

const DEMO_STORAGE_KEY = 'quiz-student-demo-state'

const DEMO_COURSES: StudentCourse[] = [
  {
    id: 'demo-java',
    name: 'Java Basics Bank',
    code: 'JAVA101',
    description: '面向第五周学生端联调演示的 Java 基础题库。',
    questionCount: 5,
    status: 'ACTIVE',
  },
  {
    id: 'demo-data',
    name: 'Data Structure Bank',
    code: 'CS201',
    description: '包含顺序刷题和随机刷题演示数据的数据结构题库。',
    questionCount: 5,
    status: 'ACTIVE',
  },
  {
    id: 'demo-network',
    name: 'Computer Network Bank',
    code: 'NET301',
    description: '用于成绩页和错题本展示的网络基础题库。',
    questionCount: 5,
    status: 'ACTIVE',
  },
]

const DEMO_QUESTION_BANK: Omit<PracticeQuestion, 'courseId'>[] = [
  {
    id: 'demo-q-1',
    type: 'SINGLE_CHOICE',
    difficulty: 'EASY',
    score: 5,
    content: '在 Java 中负责自动回收不再使用对象的机制是？',
    options: [
      { key: 'A', content: 'GC 垃圾回收器' },
      { key: 'B', content: 'JIT 编译器' },
      { key: 'C', content: '类加载器' },
      { key: 'D', content: '注解处理器' },
    ],
    answer: 'A',
    answerAnalysis: 'GC 会在 JVM 运行期回收不再被引用的对象，减少内存泄漏风险。',
    tags: ['Java', 'JVM'],
  },
  {
    id: 'demo-q-2',
    type: 'MULTIPLE_CHOICE',
    difficulty: 'MEDIUM',
    score: 10,
    content: '下列哪些属于 HTTP 常见状态码？',
    options: [
      { key: 'A', content: '200' },
      { key: 'B', content: '301' },
      { key: 'C', content: '404' },
      { key: 'D', content: '700' },
    ],
    answer: 'A,B,C',
    answerAnalysis: '200 表示成功，301 表示重定向，404 表示资源不存在；700 不是标准状态码。',
    tags: ['HTTP', '网络'],
  },
  {
    id: 'demo-q-3',
    type: 'TRUE_FALSE',
    difficulty: 'EASY',
    score: 5,
    content: '队列是一种先进先出（FIFO）的线性结构。',
    options: [
      { key: 'A', content: '正确' },
      { key: 'B', content: '错误' },
    ],
    answer: 'A',
    answerAnalysis: '队列的入队和出队顺序遵循 FIFO，和栈的后进先出相反。',
    tags: ['数据结构', '队列'],
  },
  {
    id: 'demo-q-4',
    type: 'FILL_BLANK',
    difficulty: 'MEDIUM',
    score: 8,
    content: '在 SQL 中，用于排序查询结果的关键字是 ____。',
    options: [],
    answer: 'ORDER BY',
    answerAnalysis: '`ORDER BY` 用于指定升序或降序排序规则。',
    tags: ['SQL', '数据库'],
  },
  {
    id: 'demo-q-5',
    type: 'SINGLE_CHOICE',
    difficulty: 'HARD',
    score: 10,
    content: 'Spring Boot 默认内嵌的 Web 容器是？',
    options: [
      { key: 'A', content: 'Tomcat' },
      { key: 'B', content: 'Jetty' },
      { key: 'C', content: 'Undertow' },
      { key: 'D', content: 'Netty' },
    ],
    answer: 'A',
    answerAnalysis: '在未额外替换依赖时，Spring Boot Web Starter 默认使用 Tomcat。',
    tags: ['Spring Boot', '后端'],
  },
]

const DEMO_SCORE_RECORDS: ScoreRecord[] = [
  {
    id: 'demo-score-1',
    examId: 'demo-exam-1',
    examName: 'Java 基础周测',
    courseName: 'Java Basics Bank',
    totalScore: 86,
    fullScore: 100,
    objectiveScore: 74,
    subjectiveScore: 12,
    accuracyRate: 0.86,
    status: 'GRADED',
    reviewAvailable: true,
    submittedAt: '2026-04-10 19:20',
  },
  {
    id: 'demo-score-2',
    examId: 'demo-exam-2',
    examName: '数据结构练习测验',
    courseName: 'Data Structure Bank',
    totalScore: 92,
    fullScore: 100,
    objectiveScore: 82,
    subjectiveScore: 10,
    accuracyRate: 0.92,
    status: 'GRADED',
    reviewAvailable: true,
    submittedAt: '2026-04-08 20:05',
  },
  {
    id: 'demo-score-3',
    examId: 'demo-exam-3',
    examName: '计算机网络单元测试',
    courseName: 'Computer Network Bank',
    totalScore: 78,
    fullScore: 100,
    objectiveScore: 68,
    subjectiveScore: 10,
    accuracyRate: 0.78,
    status: 'GRADED',
    reviewAvailable: true,
    submittedAt: '2026-04-05 18:30',
  },
]

function getDemoQuestionTemplate(questionId: string) {
  const question = DEMO_QUESTION_BANK.find((item) => item.id === questionId)
  if (!question) {
    throw new Error(`Unknown demo question: ${questionId}`)
  }
  return question
}

function createDemoReviewQuestion(
  questionId: string,
  sortOrder: number,
  studentAnswer: string,
  correct: boolean,
  awardedScore: number,
): ExamReviewQuestion {
  const question = getDemoQuestionTemplate(questionId)
  return {
    questionId: question.id,
    sortOrder,
    type: question.type,
    difficulty: question.difficulty,
    score: question.score,
    content: question.content,
    options: question.options,
    answer: question.answer,
    answerAnalysis: question.answerAnalysis,
    tags: question.tags,
    studentAnswer,
    correct,
    awardedScore,
  }
}

const DEMO_SCORE_REVIEWS: Record<string, ScoreReview> = {
  'demo-score-1': {
    id: 'demo-exam-1',
    name: 'Java 基础周测',
    courseId: 'demo-java',
    courseName: 'Java Basics Bank',
    totalScore: 25,
    duration: 45,
    questionCount: 3,
    status: 'COMPLETED',
    generationMode: 'AUTO',
    sections: [
      { type: 'SINGLE_CHOICE', count: 2, scorePerQuestion: 5 },
      { type: 'MULTIPLE_CHOICE', count: 1, scorePerQuestion: 10 },
    ],
    questions: [
      createDemoReviewQuestion('demo-q-1', 1, 'A', true, 5),
      createDemoReviewQuestion('demo-q-2', 2, 'A,C', false, 0),
      createDemoReviewQuestion('demo-q-5', 3, 'A', true, 10),
    ],
  },
  'demo-score-2': {
    id: 'demo-exam-2',
    name: '数据结构练习测验',
    courseId: 'demo-data',
    courseName: 'Data Structure Bank',
    totalScore: 18,
    duration: 35,
    questionCount: 3,
    status: 'COMPLETED',
    generationMode: 'MANUAL',
    sections: [
      { type: 'TRUE_FALSE', count: 1, scorePerQuestion: 5 },
      { type: 'FILL_BLANK', count: 1, scorePerQuestion: 8 },
      { type: 'SINGLE_CHOICE', count: 1, scorePerQuestion: 5 },
    ],
    questions: [
      createDemoReviewQuestion('demo-q-3', 1, 'A', true, 5),
      createDemoReviewQuestion('demo-q-4', 2, 'ORDER BY', true, 8),
      createDemoReviewQuestion('demo-q-1', 3, 'B', false, 0),
    ],
  },
  'demo-score-3': {
    id: 'demo-exam-3',
    name: '计算机网络单元测试',
    courseId: 'demo-network',
    courseName: 'Computer Network Bank',
    totalScore: 20,
    duration: 40,
    questionCount: 3,
    status: 'COMPLETED',
    generationMode: 'AUTO',
    sections: [
      { type: 'MULTIPLE_CHOICE', count: 1, scorePerQuestion: 10 },
      { type: 'TRUE_FALSE', count: 1, scorePerQuestion: 5 },
      { type: 'SINGLE_CHOICE', count: 1, scorePerQuestion: 5 },
    ],
    questions: [
      createDemoReviewQuestion('demo-q-2', 1, 'A,B,C', true, 10),
      createDemoReviewQuestion('demo-q-3', 2, 'B', false, 0),
      createDemoReviewQuestion('demo-q-5', 3, 'A', true, 5),
    ],
  },
}

const DEMO_KNOWLEDGE_POINTS: Record<string, KnowledgePointStat> = {
  Java: {
    knowledgePoint: 'Java',
    questionCount: 5,
    attemptedCount: 11,
    correctCount: 9,
    masteryRate: 81.82,
    masteryLevel: '良好',
  },
  JVM: {
    knowledgePoint: 'JVM',
    questionCount: 3,
    attemptedCount: 7,
    correctCount: 6,
    masteryRate: 85.71,
    masteryLevel: '优秀',
  },
  队列: {
    knowledgePoint: '队列',
    questionCount: 4,
    attemptedCount: 9,
    correctCount: 8,
    masteryRate: 88.89,
    masteryLevel: '优秀',
  },
  SQL: {
    knowledgePoint: 'SQL',
    questionCount: 3,
    attemptedCount: 5,
    correctCount: 3,
    masteryRate: 60,
    masteryLevel: '待加强',
  },
  HTTP: {
    knowledgePoint: 'HTTP',
    questionCount: 4,
    attemptedCount: 8,
    correctCount: 4,
    masteryRate: 50,
    masteryLevel: '薄弱',
  },
  网络: {
    knowledgePoint: '网络',
    questionCount: 3,
    attemptedCount: 6,
    correctCount: 3,
    masteryRate: 50,
    masteryLevel: '薄弱',
  },
}

const DEMO_RANKING_PEERS = {
  practice: [
    { userId: 'demo-peer-1', username: 'student2', realName: '林岚', score: 328 },
    { userId: 'demo-peer-2', username: 'student3', realName: '陈拓', score: 294 },
    { userId: 'demo-peer-3', username: 'student4', realName: '周宁', score: 271 },
    { userId: 'demo-peer-4', username: 'student5', realName: '许诺', score: 242 },
  ],
  exam: [
    { userId: 'demo-peer-5', username: 'student6', realName: '魏青', score: 95 },
    { userId: 'demo-peer-6', username: 'student7', realName: '宋禾', score: 91 },
    { userId: 'demo-peer-7', username: 'student8', realName: '唐西', score: 88 },
    { userId: 'demo-peer-8', username: 'student9', realName: '顾言', score: 84 },
  ],
} as const

function createEmptyProgressState(): DemoProgressState {
  return {
    currentIndex: 0,
    attempted: 0,
    correct: 0,
    streak: 0,
    bestStreak: 0,
    todayCount: 0,
    completedIds: [],
    activeQuestionId: undefined,
    activeQuestionMode: undefined,
    activeQuestionSubmitted: false,
    activeQuestionCorrect: undefined,
  }
}

function createDefaultDemoState(): DemoState {
  return {
    progressByCourse: {},
    wrongBook: [],
    scoreRecords: DEMO_SCORE_RECORDS,
  }
}

function readDemoState(): DemoState {
  if (typeof window === 'undefined') {
    return createDefaultDemoState()
  }

  const cached = window.localStorage.getItem(DEMO_STORAGE_KEY)
  if (!cached) {
    return createDefaultDemoState()
  }

  try {
    return {
      ...createDefaultDemoState(),
      ...JSON.parse(cached),
    } as DemoState
  } catch {
    return createDefaultDemoState()
  }
}

function writeDemoState(state: DemoState) {
  if (typeof window === 'undefined') {
    return
  }
  window.localStorage.setItem(DEMO_STORAGE_KEY, JSON.stringify(state))
}

function getDemoQuestions(courseId: string) {
  return DEMO_QUESTION_BANK.map((question) => ({
    ...question,
    courseId,
  }))
}

function normalizeDifficulty(value: unknown): PracticeQuestion['difficulty'] {
  if (value === 'EASY' || value === 'MEDIUM' || value === 'HARD') {
    return value
  }
  return 'MEDIUM'
}

function normalizeQuestionType(value: unknown): PracticeQuestion['type'] {
  if (
    value === 'SINGLE_CHOICE' ||
    value === 'MULTIPLE_CHOICE' ||
    value === 'TRUE_FALSE' ||
    value === 'FILL_BLANK' ||
    value === 'SHORT_ANSWER'
  ) {
    return value
  }
  return 'SINGLE_CHOICE'
}

function normalizeOptions(options: unknown): QuestionOption[] {
  if (!Array.isArray(options)) {
    return []
  }

  return options.map((option, index) => {
    if (typeof option === 'string') {
      return { key: String.fromCharCode(65 + index), content: option }
    }

    const value = option as { key?: string; content?: string; value?: string }
    return {
      key: value.key || String.fromCharCode(65 + index),
      content: value.content || value.value || '',
    }
  })
}

function normalizeQuestion(raw: Record<string, unknown>, courseId?: string): PracticeQuestion {
  return {
    id: String(raw.id || raw.questionId || raw._id || ''),
    courseId: String(raw.courseId || courseId || ''),
    type: normalizeQuestionType(raw.type),
    difficulty: normalizeDifficulty(raw.difficulty),
    score: Number(raw.score || 0),
    content: String(raw.content || ''),
    options: normalizeOptions(raw.options),
    answer: String(raw.answer || raw.correctAnswer || ''),
    answerAnalysis: String(raw.answerAnalysis || raw.analysis || ''),
    tags: Array.isArray(raw.tags) ? raw.tags.map((item) => String(item)) : [],
  }
}

function normalizeProgress(raw: Record<string, unknown>): PracticeProgress {
  const stats = (raw.stats as Record<string, unknown> | undefined) || {}
  const totalAttempted = Number(raw.totalAttempted || stats.totalAttempted || 0)
  const totalCorrect = Number(raw.totalCorrect || stats.totalCorrect || 0)
  const accuracyRate =
    Number(raw.accuracyRate || stats.accuracyRate || 0) || (totalAttempted ? totalCorrect / totalAttempted : 0)

  return {
    totalAttempted,
    totalCorrect,
    accuracyRate,
    streakCount: Number(raw.streakCount || stats.streakCount || 0),
    bestStreak: Number(raw.bestStreak || stats.bestStreak || 0),
    totalWrong: Number(raw.totalWrong || raw.wrongCount || 0) || Math.max(0, totalAttempted - totalCorrect),
    todayCount: Number(raw.todayCount || 0),
    completedCount:
      Number(raw.completedCount || raw.currentIndex || 0) ||
      (Array.isArray(raw.completedQuestions) ? raw.completedQuestions.length : totalAttempted),
  }
}

function normalizeWrongBookItem(raw: Record<string, unknown>): WrongBookItem {
  const question = normalizeQuestion(raw)
  return {
    ...question,
    courseName: raw.courseName ? String(raw.courseName) : undefined,
    studentAnswer: String(raw.studentAnswer || raw.wrongAnswer || ''),
    wrongCount: Number(raw.wrongCount || 1),
    lastWrongAt: String(raw.lastWrongAt || raw.updatedAt || ''),
  }
}

function normalizeSubmitPracticeResult(raw: Record<string, unknown>): SubmitPracticeResult {
  return {
    isCorrect: Boolean(raw.isCorrect ?? raw.correct),
    correctAnswer: String(raw.correctAnswer || raw.answer || ''),
    answerAnalysis: String(raw.answerAnalysis || raw.analysis || ''),
    progress: normalizeProgress((raw.progress as Record<string, unknown> | undefined) || {}),
  }
}

function normalizeScoreRecord(raw: Record<string, unknown>): ScoreRecord {
  return {
    id: String(raw.id || raw._id || ''),
    examId: raw.examId ? String(raw.examId) : undefined,
    examName: String(raw.examName || raw.title || raw.name || ''),
    courseName: String(raw.courseName || ''),
    totalScore: Number(raw.totalScore || raw.score || 0),
    fullScore: Number(raw.fullScore || raw.maxScore || raw.totalScore || 100),
    objectiveScore: Number(raw.objectiveScore || 0),
    subjectiveScore: Number(raw.subjectiveScore || 0),
    accuracyRate: Number(raw.accuracyRate || 0),
    status:
      raw.status === 'IN_PROGRESS' || raw.status === 'SUBMITTED' || raw.status === 'GRADED'
        ? raw.status
        : 'GRADED',
    reviewAvailable: Boolean(raw.reviewAvailable || (raw.status === 'GRADED' && raw.examId)),
    submittedAt: String(raw.submittedAt || raw.submitTime || ''),
  }
}

function normalizeStudentExamItem(raw: Record<string, unknown>): StudentExamItem {
  return {
    id: String(raw.id || raw._id || ''),
    name: String(raw.name || raw.examName || ''),
    courseId: String(raw.courseId || ''),
    courseName: String(raw.courseName || ''),
    totalScore: Number(raw.totalScore || raw.fullScore || 0),
    duration: Number(raw.duration || 0),
    questionCount: Number(raw.questionCount || 0),
    status: String(raw.status || 'PUBLISHED'),
    sections: Array.isArray(raw.sections)
      ? raw.sections.map((item) => ({
          type: normalizeQuestionType((item as Record<string, unknown>).type),
          count: Number((item as Record<string, unknown>).count || 0),
          scorePerQuestion: Number((item as Record<string, unknown>).scorePerQuestion || 0),
        }))
      : [],
    submitted: Boolean(raw.submitted),
    resultId: raw.resultId ? String(raw.resultId) : undefined,
    score: raw.score == null ? undefined : Number(raw.score),
    resultStatus:
      raw.resultStatus === 'IN_PROGRESS' || raw.resultStatus === 'SUBMITTED' || raw.resultStatus === 'GRADED'
        ? raw.resultStatus
        : undefined,
    submittedAt: raw.submittedAt ? String(raw.submittedAt) : undefined,
  }
}

function normalizeExamReviewQuestion(raw: Record<string, unknown>): ExamReviewQuestion {
  return {
    questionId: String(raw.questionId || raw.id || raw._id || ''),
    sortOrder: Number(raw.sortOrder || 0),
    type: normalizeQuestionType(raw.type),
    difficulty: normalizeDifficulty(raw.difficulty),
    score: Number(raw.score || raw.awardedScore || 0),
    content: String(raw.content || ''),
    options: normalizeOptions(raw.options),
    answer: raw.answer ? String(raw.answer) : undefined,
    answerAnalysis: raw.answerAnalysis ? String(raw.answerAnalysis) : undefined,
    tags: Array.isArray(raw.tags) ? raw.tags.map((item) => String(item)) : [],
    studentAnswer: raw.studentAnswer ? String(raw.studentAnswer) : undefined,
    correct: typeof raw.correct === 'boolean' ? raw.correct : undefined,
    awardedScore: raw.awardedScore == null ? undefined : Number(raw.awardedScore),
  }
}

function normalizeScoreReview(raw: Record<string, unknown>): ScoreReview {
  const questions = Array.isArray(raw.questions)
    ? raw.questions.map((item) => normalizeExamReviewQuestion(item as Record<string, unknown>))
    : []

  return {
    id: String(raw.id || raw._id || ''),
    name: String(raw.name || raw.examName || ''),
    courseId: String(raw.courseId || ''),
    courseName: String(raw.courseName || ''),
    totalScore: Number(raw.totalScore || 0),
    duration: Number(raw.duration || 0),
    questionCount: Number(raw.questionCount || questions.length),
    status: String(raw.status || 'COMPLETED'),
    generationMode: raw.generationMode === 'MANUAL' ? 'MANUAL' : 'AUTO',
    sections: Array.isArray(raw.sections)
      ? raw.sections.map((item) => ({
          type: normalizeQuestionType((item as Record<string, unknown>).type),
          count: Number((item as Record<string, unknown>).count || 0),
          scorePerQuestion: Number((item as Record<string, unknown>).scorePerQuestion || 0),
        }))
      : [],
    questions,
  }
}

function normalizeScoreTrend(raw: Record<string, unknown>): ScoreTrend {
  return {
    examId: raw.examId ? String(raw.examId) : undefined,
    examName: String(raw.examName || raw.name || ''),
    score: Number(raw.score || raw.totalScore || 0),
    fullScore: Number(raw.fullScore || 100),
    submittedAt: String(raw.submittedAt || ''),
  }
}

function normalizeKnowledgePointStat(raw: Record<string, unknown>, fallbackKey?: string): KnowledgePointStat {
  return {
    knowledgePoint: String(raw.knowledgePoint || fallbackKey || ''),
    questionCount: Number(raw.questionCount || 0),
    attemptedCount: Number(raw.attemptedCount || 0),
    correctCount: Number(raw.correctCount || 0),
    masteryRate: Number(raw.masteryRate || 0),
    masteryLevel: String(raw.masteryLevel || '未测试'),
  }
}

function normalizeRankingEntry(raw: Record<string, unknown>): RankingEntry {
  return {
    rank: Number(raw.rank || 0),
    userId: String(raw.userId || ''),
    username: String(raw.username || ''),
    realName: String(raw.realName || raw.username || ''),
    score: Number(raw.score || 0),
    highlighted: Boolean(raw.highlighted),
  }
}

function normalizeRankingBoard(raw: Record<string, unknown>): RankingBoard {
  return {
    type: raw.type === 'exam' ? 'exam' : 'practice',
    currentUserRank: raw.currentUserRank == null ? null : Number(raw.currentUserRank),
    currentUserScore: raw.currentUserScore == null ? null : Number(raw.currentUserScore),
    entries: Array.isArray(raw.entries)
      ? raw.entries.map((item) => normalizeRankingEntry(item as Record<string, unknown>))
      : [],
  }
}

function normalizeStudentReport(raw: Record<string, unknown>): StudentReport {
  const rawKnowledgePoints = (raw.knowledgePoints as Record<string, unknown> | undefined) || {}
  const knowledgePoints = Object.entries(rawKnowledgePoints).reduce<Record<string, KnowledgePointStat>>(
    (acc, [key, value]) => {
      acc[key] = normalizeKnowledgePointStat((value as Record<string, unknown>) || {}, key)
      return acc
    },
    {},
  )

  return {
    studentId: String(raw.studentId || ''),
    studentName: String(raw.studentName || ''),
    totalExams: Number(raw.totalExams || 0),
    averageScore: Number(raw.averageScore || 0),
    highestScore: Number(raw.highestScore || 0),
    lowestScore: Number(raw.lowestScore || 0),
    passRate: Number(raw.passRate || 0),
    scoreTrends: Array.isArray(raw.scoreTrends)
      ? raw.scoreTrends.map((item) => normalizeScoreTrend(item as Record<string, unknown>))
      : [],
    knowledgePoints,
    weakKnowledgePoints: Array.isArray(raw.weakKnowledgePoints)
      ? raw.weakKnowledgePoints.map((item) => String(item))
      : [],
    strongKnowledgePoints: Array.isArray(raw.strongKnowledgePoints)
      ? raw.strongKnowledgePoints.map((item) => String(item))
      : [],
  }
}

function normalizeCourse(raw: Record<string, unknown>): StudentCourse {
  return {
    id: String(raw.id || raw._id || ''),
    name: String(raw.name || ''),
    code: raw.code ? String(raw.code) : null,
    description: String(raw.description || ''),
    questionCount: Number(raw.questionCount || 0),
    status: String(raw.status || 'ACTIVE'),
  }
}

function buildDemoStudentReport(): StudentReport {
  const records = [...readDemoState().scoreRecords]
  const totalExams = records.length
  const averageScore = totalExams
    ? Math.round((records.reduce((sum, item) => sum + item.totalScore, 0) / totalExams) * 100) / 100
    : 0
  const highestScore = totalExams ? Math.max(...records.map((item) => item.totalScore)) : 0
  const lowestScore = totalExams ? Math.min(...records.map((item) => item.totalScore)) : 0
  const passRate = totalExams
    ? Math.round((records.filter((item) => item.totalScore >= 60).length / totalExams) * 10000) / 100
    : 0
  const scoreTrends = records
    .slice()
    .reverse()
    .slice(-10)
    .map((record) => ({
      examId: record.examId,
      examName: record.examName,
      score: record.totalScore,
      fullScore: record.fullScore,
      submittedAt: record.submittedAt,
    }))
  const studentName =
    typeof window !== 'undefined' ? window.localStorage.getItem('realName') || '演示学生' : '演示学生'

  return {
    studentId: 'demo-student',
    studentName,
    totalExams,
    averageScore,
    highestScore,
    lowestScore,
    passRate,
    scoreTrends,
    knowledgePoints: DEMO_KNOWLEDGE_POINTS,
    weakKnowledgePoints: ['HTTP', '网络'],
    strongKnowledgePoints: ['JVM', '队列'],
  }
}

function buildDemoPracticeRankingScore(state: DemoState) {
  const progressList = Object.values(state.progressByCourse)
  const totalAttempted = progressList.reduce((sum, item) => sum + item.attempted, 0)
  const totalCorrect = progressList.reduce((sum, item) => sum + item.correct, 0)
  const totalWrong = progressList.reduce((sum, item) => sum + (item.attempted - item.correct), 0)
  const bestStreak = progressList.reduce((max, item) => Math.max(max, item.bestStreak), 0)
  return Math.max(0, totalCorrect * 10 + totalAttempted + bestStreak * 5 - totalWrong * 2)
}

function buildDemoExamRankingScore(state: DemoState) {
  return state.scoreRecords.reduce((max, item) => Math.max(max, item.totalScore), 0)
}

function buildDemoRankingBoard(type: RankingBoard['type'], limit = 5): RankingBoard {
  const state = readDemoState()
  const currentUserId = 'demo-student'
  const currentRealName =
    typeof window !== 'undefined' ? window.localStorage.getItem('realName') || '演示学生' : '演示学生'
  const currentScore =
    type === 'practice' ? buildDemoPracticeRankingScore(state) : buildDemoExamRankingScore(state)

  const entries = [
    ...DEMO_RANKING_PEERS[type],
    {
      userId: currentUserId,
      username: 'student1',
      realName: currentRealName,
      score: currentScore,
    },
  ]
    .sort((left, right) => right.score - left.score)
    .map((item, index) => ({
      rank: index + 1,
      userId: item.userId,
      username: item.username,
      realName: item.realName,
      score: item.score,
      highlighted: item.userId === currentUserId,
    }))

  const currentEntry = entries.find((item) => item.userId === currentUserId)

  return {
    type,
    currentUserRank: currentEntry?.rank ?? null,
    currentUserScore: currentScore,
    entries: entries.slice(0, limit),
  }
}

function toProgress(state: DemoProgressState, courseId: string): PracticeProgress {
  const wrongCount = readDemoState().wrongBook.filter((item) => item.courseId === courseId).length

  return {
    totalAttempted: state.attempted,
    totalCorrect: state.correct,
    accuracyRate: state.attempted ? state.correct / state.attempted : 0,
    streakCount: state.streak,
    bestStreak: state.bestStreak,
    totalWrong: wrongCount,
    todayCount: state.todayCount,
    completedCount: state.completedIds.length,
  }
}

function sortAnswer(value: string) {
  return value
    .split(',')
    .map((item) => item.trim().toUpperCase())
    .filter(Boolean)
    .sort()
    .join(',')
}

function judgeAnswer(question: PracticeQuestion, answer: string) {
  if (question.type === 'MULTIPLE_CHOICE') {
    return sortAnswer(answer) === sortAnswer(question.answer)
  }

  return answer.trim().toUpperCase() === question.answer.trim().toUpperCase()
}

async function requestWithFallback<T>(
  action: () => Promise<ApiEnvelope<T>>,
  fallback: () => T,
): Promise<StudentResult<T>> {
  try {
    const res = await action()
    return {
      source: 'api',
      data: res.data,
    }
  } catch {
    return {
      source: 'demo',
      data: fallback(),
    }
  }
}

export async function loadStudentCourses(keyword?: string) {
  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<StudentCourse[]>>('/api/courses', {
        params: { keyword: keyword || undefined },
      }),
    () => DEMO_COURSES,
  ).then((result) => ({
    ...result,
    data: result.data.map((course) => normalizeCourse(course as unknown as Record<string, unknown>)),
  }))
}

export async function loadPracticeProgress(courseId: string) {
  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<PracticeProgress>>('/api/practice/progress', {
        params: { courseId },
      }),
    () => {
      const state = readDemoState()
      const progressState = state.progressByCourse[courseId] || createEmptyProgressState()
      return toProgress(progressState, courseId)
    },
  ).then((result) => ({
    ...result,
    data: normalizeProgress(result.data as unknown as Record<string, unknown>),
  }))
}

export async function loadPracticeQuestion(payload: LoadPracticeQuestionPayload) {
  const path = payload.mode === 'RANDOM' ? '/api/practice/random' : '/api/practice/next'

  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<PracticeQuestion>>(path, {
        params: {
          courseId: payload.courseId,
          difficulty: payload.difficulty || undefined,
          tags: payload.tags?.length ? payload.tags.join(',') : undefined,
        },
      }),
    () => {
      const state = readDemoState()
      const progressState = state.progressByCourse[payload.courseId] || createEmptyProgressState()
      const questions = getDemoQuestions(payload.courseId)
      let currentQuestion: PracticeQuestion

      if (payload.mode === 'SEQUENTIAL') {
        currentQuestion = questions[progressState.currentIndex % questions.length]
      } else {
        const untouched = questions.filter((question) => !progressState.completedIds.includes(question.id))
        const candidates = untouched.length > 0 ? untouched : questions
        const filtered = payload.difficulty
          ? candidates.filter((question) => question.difficulty === payload.difficulty)
          : candidates
        const pool = filtered.length > 0 ? filtered : candidates
        currentQuestion = pool[Math.floor(Math.random() * pool.length)]
      }

      progressState.activeQuestionId = currentQuestion.id
      progressState.activeQuestionMode = payload.mode
      progressState.activeQuestionSubmitted = false
      progressState.activeQuestionCorrect = undefined
      state.progressByCourse[payload.courseId] = progressState
      writeDemoState(state)
      return currentQuestion
    },
  ).then((result) => ({
    ...result,
    data: normalizeQuestion(result.data as unknown as Record<string, unknown>, payload.courseId),
  }))
}

export async function submitPracticeAnswer(payload: SubmitPracticePayload, currentQuestion?: PracticeQuestion) {
  return requestWithFallback(
    () =>
      request.post<any, ApiEnvelope<SubmitPracticeResult>>('/api/practice/submit', {
        courseId: payload.courseId,
        questionId: payload.questionId,
        answer: payload.answer,
        mode: payload.mode,
      }),
    () => {
      if (!currentQuestion) {
        throw new Error('currentQuestion is required for demo mode')
      }

      const state = readDemoState()
      const progressState = state.progressByCourse[payload.courseId] || createEmptyProgressState()
      const isCorrect = judgeAnswer(currentQuestion, payload.answer)

      if (!progressState.activeQuestionId || progressState.activeQuestionId !== currentQuestion.id) {
        throw new Error('Current practice question has changed, please load it again before submitting')
      }

      if (progressState.activeQuestionMode && progressState.activeQuestionMode !== payload.mode) {
        throw new Error('Practice mode has changed, please load the current question again')
      }

      if (progressState.activeQuestionSubmitted) {
        return {
          isCorrect:
            typeof progressState.activeQuestionCorrect === 'boolean'
              ? progressState.activeQuestionCorrect
              : isCorrect,
          correctAnswer: currentQuestion.answer,
          answerAnalysis: currentQuestion.answerAnalysis,
          progress: toProgress(progressState, payload.courseId),
        }
      }

      progressState.attempted += 1
      progressState.todayCount += 1

      if (!progressState.completedIds.includes(currentQuestion.id)) {
        progressState.completedIds.push(currentQuestion.id)
      }

      if (payload.mode === 'SEQUENTIAL') {
        progressState.currentIndex += 1
      }

      if (isCorrect) {
        progressState.correct += 1
        progressState.streak += 1
        progressState.bestStreak = Math.max(progressState.bestStreak, progressState.streak)
      } else {
        progressState.streak = 0
        const matched = state.wrongBook.find((item) => item.id === currentQuestion.id && item.courseId === payload.courseId)
        if (matched) {
          matched.studentAnswer = payload.answer
          matched.wrongCount += 1
          matched.lastWrongAt = new Date().toISOString()
        } else {
          state.wrongBook.unshift({
            ...currentQuestion,
            courseName: payload.courseName,
            studentAnswer: payload.answer,
            wrongCount: 1,
            lastWrongAt: new Date().toISOString(),
          })
        }
      }

      progressState.activeQuestionSubmitted = true
      progressState.activeQuestionCorrect = isCorrect
      state.progressByCourse[payload.courseId] = progressState
      writeDemoState(state)

      return {
        isCorrect,
        correctAnswer: currentQuestion.answer,
        answerAnalysis: currentQuestion.answerAnalysis,
        progress: toProgress(progressState, payload.courseId),
      }
    },
  ).then((result) => ({
    ...result,
    data: normalizeSubmitPracticeResult(result.data as unknown as Record<string, unknown>),
  }))
}

export async function loadWrongBook(courseId?: string) {
  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<WrongBookItem[]>>('/api/practice/wrong-book', {
        params: { courseId: courseId || undefined },
      }),
    () => {
      const state = readDemoState()
      return state.wrongBook.filter((item) => !courseId || item.courseId === courseId)
    },
  ).then((result) => ({
    ...result,
    data: result.data.map((item) => normalizeWrongBookItem(item as unknown as Record<string, unknown>)),
  }))
}

export async function loadScoreRecords() {
  return requestWithFallback(
    () => request.get<any, ApiEnvelope<ScoreRecord[]>>('/api/analytics/my-scores'),
    () => readDemoState().scoreRecords,
  ).then((result) => ({
    ...result,
    data: result.data.map((item) => normalizeScoreRecord(item as unknown as Record<string, unknown>)),
  }))
}

export async function loadStudentReport() {
  return requestWithFallback(
    () => request.get<any, ApiEnvelope<StudentReport>>('/api/analytics/student/report'),
    () => buildDemoStudentReport(),
  ).then((result) => ({
    ...result,
    data: normalizeStudentReport(result.data as unknown as Record<string, unknown>),
  }))
}

export async function loadPracticeRanking(limit = 5) {
  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<RankingBoard>>('/api/analytics/rankings/practice', {
        params: { limit },
      }),
    () => buildDemoRankingBoard('practice', limit),
  ).then((result) => ({
    ...result,
    data: normalizeRankingBoard(result.data as unknown as Record<string, unknown>),
  }))
}

export async function loadExamRanking(limit = 5) {
  return requestWithFallback(
    () =>
      request.get<any, ApiEnvelope<RankingBoard>>('/api/analytics/rankings/exam', {
        params: { limit },
      }),
    () => buildDemoRankingBoard('exam', limit),
  ).then((result) => ({
    ...result,
    data: normalizeRankingBoard(result.data as unknown as Record<string, unknown>),
  }))
}

export async function loadScoreReview(scoreRecordId: string): Promise<StudentResult<ScoreReview>> {
  if (scoreRecordId.startsWith('demo-')) {
    const review = DEMO_SCORE_REVIEWS[scoreRecordId]
    if (!review) {
      throw new Error('未找到对应的演示试卷回顾数据')
    }
    return {
      source: 'demo',
      data: normalizeScoreReview(review as unknown as Record<string, unknown>),
    }
  }

  const res = await request.get<any, ApiEnvelope<ScoreReview>>(`/api/analytics/my-scores/${scoreRecordId}/review`)
  return {
    source: 'api',
    data: normalizeScoreReview(res.data as unknown as Record<string, unknown>),
  }
}

export async function loadStudentExams() {
  const res = await request.get<any, ApiEnvelope<StudentExamItem[]>>('/api/exams/student/available')
  return res.data.map((item) => normalizeStudentExamItem(item as unknown as Record<string, unknown>))
}

export async function loadStudentExamDetail(examId: string): Promise<StudentExamDetail> {
  const res = await request.get<any, ApiEnvelope<StudentExamDetail>>(`/api/exams/student/${examId}`)
  return normalizeScoreReview(res.data as unknown as Record<string, unknown>)
}

export async function submitStudentExam(payload: SubmitExamPayload): Promise<ScoreRecord> {
  const res = await request.post<any, ApiEnvelope<ScoreRecord>>('/api/exams/submit', payload)
  return normalizeScoreRecord(res.data as unknown as Record<string, unknown>)
}
