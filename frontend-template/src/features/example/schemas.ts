import { z } from 'zod'

/** Validation messages are translation keys in the `example` namespace, never sentences. */
export const formMessages = {
  nameRequired: 'form.errors.nameRequired',
  nameTooLong: 'form.errors.nameTooLong',
  descriptionTooLong: 'form.errors.descriptionTooLong',
} as const

export type FormMessage = (typeof formMessages)[keyof typeof formMessages]

export function isFormMessage(value: unknown): value is FormMessage {
  return Object.values<unknown>(formMessages).includes(value)
}

/** Same limits as the backend's CreateExampleRequest (@NotBlank @Size(max = 100), @Size(max = 500)). */
export const createExampleSchema = z.object({
  name: z.string().trim().min(1, formMessages.nameRequired).max(100, formMessages.nameTooLong),
  description: z.string().max(500, formMessages.descriptionTooLong),
})

export type CreateExampleValues = z.infer<typeof createExampleSchema>
