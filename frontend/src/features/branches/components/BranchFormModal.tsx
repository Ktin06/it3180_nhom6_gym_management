import { Alert, Button, Form, Input, Modal, Skeleton, Space } from 'antd'
import { isAxiosError } from 'axios'
import { useRef, useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { branchesApi } from '../api/branches-api'
import type { Branch, BranchInput } from '../types/branch'

const fields = ['code', 'name', 'address', 'phone', 'openTime', 'closeTime', 'capacity'] as const
type FormValues = { [Field in (typeof fields)[number]]?: string | number }

async function loadBranch(id: number | null) {
  return id === null ? undefined : branchesApi.detail(id)
}

export function BranchFormModal({
  branch,
  onClose,
  onSaved,
}: {
  branch: Branch | null
  onClose: () => void
  onSaved: (branch: Branch) => void
}) {
  const query = useRemoteQuery(loadBranch, branch?.id ?? null)
  const [form] = Form.useForm<FormValues>()
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string>()
  const inFlight = useRef(false)

  async function save(values: FormValues) {
    if (inFlight.current) return
    const capacity = values.capacity ? Number(values.capacity) : null
    if (
      capacity !== null &&
      (!Number.isInteger(capacity) || capacity < 1 || capacity > 2_147_483_647)
    ) {
      form.setFields([{ name: 'capacity', errors: ['Sức chứa phải là số nguyên dương hợp lệ.'] }])
      return
    }
    const input: BranchInput = {
      name: String(values.name ?? '').trim(),
      address: String(values.address ?? '').trim() || null,
      phone: String(values.phone ?? '').trim() || null,
      openTime: String(values.openTime ?? ''),
      closeTime: String(values.closeTime ?? ''),
      capacity,
    }
    if (input.openTime && input.closeTime && input.closeTime <= input.openTime) {
      form.setFields([{ name: 'closeTime', errors: ['Giờ đóng cửa phải sau giờ mở cửa.'] }])
      return
    }
    inFlight.current = true
    setPending(true)
    setError(undefined)
    try {
      const saved = branch
        ? await branchesApi.update(branch.id, input)
        : await branchesApi.create({
            ...input,
            code: String(values.code ?? '')
              .trim()
              .toUpperCase(),
          })
      onSaved(saved)
    } catch (cause) {
      setError(errorMessage(cause))
      const invalid: unknown = isAxiosError(cause) ? cause.response?.data?.errors : undefined
      if (invalid && typeof invalid === 'object') {
        form.setFields(
          fields.flatMap((name) => {
            const message: unknown = Object.getOwnPropertyDescriptor(invalid, name)?.value
            return typeof message === 'string' ? [{ name, errors: [message] }] : []
          }),
        )
      }
    } finally {
      setPending(false)
      inFlight.current = false
    }
  }

  return (
    <Modal
      open
      title={branch ? `Sửa chi nhánh ${branch.code}` : 'Thêm chi nhánh'}
      footer={null}
      onCancel={onClose}
      closable={!pending}
      mask={{ closable: !pending }}
      keyboard={!pending}
    >
      {branch && query.loading && <Skeleton active />}
      {branch && Boolean(query.error) && (
        <Alert
          type="error"
          showIcon
          title={errorMessage(query.error)}
          action={<Button onClick={query.reload}>Thử lại</Button>}
        />
      )}
      {(!branch || query.data) && (
        <Form
          form={form}
          layout="vertical"
          disabled={pending}
          initialValues={query.data}
          onFinish={(values) => void save(values)}
        >
          {error && <Alert type="error" showIcon title={error} />}
          <div className="branch-form-fields">
            <Form.Item
              name="code"
              label="Mã chi nhánh"
              rules={[{ required: true, message: 'Nhập mã chi nhánh.' }]}
            >
              <Input readOnly={Boolean(branch)} maxLength={20} />
            </Form.Item>
            <Form.Item
              name="name"
              label="Tên chi nhánh"
              rules={[{ required: true, whitespace: true, message: 'Nhập tên chi nhánh.' }]}
            >
              <Input maxLength={255} />
            </Form.Item>
            <Form.Item name="address" label="Địa chỉ">
              <Input maxLength={255} />
            </Form.Item>
            <Form.Item name="phone" label="Số điện thoại">
              <Input type="tel" />
            </Form.Item>
            <Form.Item
              name="openTime"
              label="Giờ mở cửa"
              rules={[{ required: true, message: 'Nhập giờ mở cửa.' }]}
            >
              <Input type="time" />
            </Form.Item>
            <Form.Item
              name="closeTime"
              label="Giờ đóng cửa"
              dependencies={['openTime']}
              rules={[
                { required: true, message: 'Nhập giờ đóng cửa.' },
                ({ getFieldValue }) => ({
                  validator(_, value: string | undefined) {
                    const openTime = getFieldValue('openTime') as string | undefined
                    if (openTime && value && value <= openTime) {
                      return Promise.reject(new Error('Giờ đóng cửa phải sau giờ mở cửa.'))
                    }
                    return Promise.resolve()
                  },
                }),
              ]}
            >
              <Input type="time" />
            </Form.Item>
            <Form.Item name="capacity" label="Sức chứa">
              <Input type="number" min={1} step={1} inputMode="numeric" />
            </Form.Item>
          </div>
          <Space wrap>
            <Button onClick={onClose}>Hủy</Button>
            <Button type="primary" htmlType="submit" loading={pending}>
              Lưu
            </Button>
          </Space>
        </Form>
      )}
    </Modal>
  )
}
