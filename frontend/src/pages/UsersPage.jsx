import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from '../router';
import { usersApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FilterBar, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { DataTable } from '../components/DataTable';
import { ImageThumb, ImageUploadField } from '../components/ImageField';
import { ConfirmDialog, Modal } from '../components/Modal';
import { matchesQuery } from '../utils/filterUtils';

const ALL_ROLES = ['SUPER_ADMIN', 'DA', 'FARMER', 'BANK_SUPER_OFFICER', 'BANK_SUB_OFFICER'];

export function UsersPage() {
  const { user: currentUser } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [confirmTarget, setConfirmTarget] = useState(null);
  const [editTarget, setEditTarget] = useState(null);
  const [modalMode, setModalMode] = useState('view'); // 'view' | 'edit' | 'reset'
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState(null);
  const [editError, setEditError] = useState(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [form, setForm] = useState({
    fullName: '',
    username: '',
    password: '',
    phoneNumber: '',
    email: '',
    profilePhoto: '',
    roles: ['DA'],
  });

  const [editForm, setEditForm] = useState({
    fullName: '',
    phoneNumber: '',
    email: '',
    profilePhoto: '',
    roles: [],
    adminPassword: '',
    newPassword: '',
    confirmPassword: '',
  });

  const [refreshTick, setRefreshTick] = useState(0);
  const load = useCallback(() => setRefreshTick((n) => n + 1), []);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(async () => {
      if (!active) return;
      setLoading(true);
      setError(null);
      try {
        const data = await usersApi.list();
        if (active) setUsers(data);
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    });
    return () => { active = false; };
  }, [refreshTick]);

  const filteredUsers = useMemo(() => users.filter((u) => {
    if (roleFilter && !(u.roles || []).includes(roleFilter)) return false;
    if (statusFilter === 'ACTIVE' && !u.isActive) return false;
    if (statusFilter === 'INACTIVE' && u.isActive) return false;
    return matchesQuery(u, searchQuery, ['fullName', 'username', 'phoneNumber', 'email', 'roles']);
  }), [users, roleFilter, statusFilter, searchQuery]);

  const toggleRole = (role) => {
    setForm((prev) => ({ ...prev, roles: [role] }));
  };

  const toggleEditRole = (role) => {
    setEditForm((prev) => ({ ...prev, roles: [role] }));
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    if (form.roles.length === 0) {
      setFormError('Select at least one role.');
      return;
    }
    setSaving(true);
    setFormError(null);
    try {
      await usersApi.create({
        ...form,
        phoneNumber: form.phoneNumber || null,
        email: form.email || null,
        profilePhoto: form.profilePhoto || null,
      });
      toast.success('User created successfully.');
      setModalOpen(false);
      setForm({ fullName: '', username: '', password: '', phoneNumber: '', email: '', profilePhoto: '', roles: ['DA'] });
      await load();
    } catch (err) {
      setFormError(err);
    } finally {
      setSaving(false);
    }
  };

  const handleToggleStatus = async () => {
    if (!confirmTarget) return;
    setSaving(true);
    try {
      await usersApi.updateStatus(confirmTarget.id, !confirmTarget.isActive);
      toast.success('User status updated.');
      setConfirmTarget(null);
      await load();
    } catch (err) {
      setError(err);
      setConfirmTarget(null);
    } finally {
      setSaving(false);
    }
  };

  const openViewModal = (u) => {
    setEditTarget(u);
    setModalMode('view');
    setEditForm({
      fullName: u.fullName || '',
      phoneNumber: u.phoneNumber || '',
      email: u.email || '',
      profilePhoto: u.profilePhoto || '',
      roles: u.roles && u.roles.length > 0 ? [u.roles[0]] : ['DA'],
      adminPassword: '',
      newPassword: '',
      confirmPassword: '',
    });
    setEditError(null);
  };

  const handleUpdateUser = async (e) => {
    e.preventDefault();
    if (!editTarget) return;
    if (editForm.roles.length === 0) {
      setEditError('Select at least one role.');
      return;
    }
    setSaving(true);
    setEditError(null);
    try {
      const updated = await usersApi.update(editTarget.id, {
        fullName: editForm.fullName.trim(),
        phoneNumber: editForm.phoneNumber.trim() || null,
        email: editForm.email.trim() || null,
        profilePhoto: editForm.profilePhoto.trim() || '',
        roles: editForm.roles,
        newPassword: null,
        adminPassword: null,
      });
      toast.success(`Profile updated for ${editTarget.username}.`);
      setEditTarget(updated);
      setModalMode('view');
      await load();
    } catch (err) {
      setEditError(err);
    } finally {
      setSaving(false);
    }
  };

  const handleResetUserPassword = async (e) => {
    e.preventDefault();
    if (!editTarget) return;
    if (!editForm.adminPassword.trim()) {
      setEditError('Enter your Super Admin password to authorize resetting this user password.');
      return;
    }
    if (editForm.newPassword !== editForm.confirmPassword) {
      setEditError('New password and confirmation do not match.');
      return;
    }
    setSaving(true);
    setEditError(null);
    try {
      const updated = await usersApi.resetPassword(editTarget.id, {
        adminPassword: editForm.adminPassword,
        newPassword: editForm.newPassword,
      });
      toast.success(`Password reset for ${editTarget.username}.`);
      setEditTarget(updated);
      setEditForm((prev) => ({ ...prev, adminPassword: '', newPassword: '', confirmPassword: '' }));
      setModalMode('view');
    } catch (err) {
      setEditError(err);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <PageHeader
        className="mobile-actions-right"
        title={t('users')}
        subtitle="Manage platform users, role assignments, account status, and profile updates."
        actions={(
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              setFormError(null);
              setModalOpen(true);
            }}
          >
            + {t('create')}
          </button>
        )}
      />

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <div className="card">
        <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
          <h3 className="card-title">{t('users')} ({filteredUsers.length})</h3>
          <FilterBar
            searchValue={searchQuery}
            onSearchChange={setSearchQuery}
            searchPlaceholder="Search name, username, phone, email..."
            hasActiveFilter={Boolean(searchQuery || roleFilter || statusFilter)}
            onClear={() => {
              setSearchQuery('');
              setRoleFilter('');
              setStatusFilter('');
            }}
            selects={[
              {
                key: 'role',
                ariaLabel: 'Role filter',
                value: roleFilter,
                onChange: setRoleFilter,
                searchable: false,
                options: [
                  { value: '', label: 'All Roles' },
                  ...ALL_ROLES.map((r) => ({ value: r, label: t(r) })),
                ],
              },
              {
                key: 'status',
                ariaLabel: 'Status filter',
                value: statusFilter,
                onChange: setStatusFilter,
                searchable: false,
                options: [
                  { value: '', label: t('allStatuses') },
                  { value: 'ACTIVE', label: t('active') },
                  { value: 'INACTIVE', label: t('inactive') },
                ],
              },
            ]}
          />
        </div>

        <DataTable
          loading={loading}
          rows={filteredUsers}
          columns={[
            {
              key: 'profilePhoto',
              label: t('photo'),
              render: (u) => <ImageThumb src={u.profilePhoto} alt={u.fullName} size={36} />,
            },
            { key: 'fullName', label: t('fullName') },
            { key: 'username', label: t('username') },
            { key: 'phoneNumber', label: t('phoneNumber') },
            { key: 'email', label: t('email') },
            {
              key: 'roles',
              label: 'Roles',
              render: (u) => (
                <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                  {(u.roles || []).map((r) => <StatusBadge key={r} value={r} label={t(r)} />)}
                </div>
              ),
            },
            {
              key: 'isActive',
              label: t('status'),
              render: (u) => <StatusBadge value={u.isActive ? 'ACTIVE' : 'INACTIVE'} label={u.isActive ? t('active') : t('inactive')} />,
            },
            {
              key: 'actions',
              label: t('actions'),
              render: (u) => {
                const isSuperAdminRow = (u.roles || []).includes('SUPER_ADMIN');
                if (isSuperAdminRow) {
                  return (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={() => openViewModal(u)}
                      >
                        View
                      </button>
                      {u.id === currentUser?.userId && (
                        <Link to="/security" className="btn btn-sm btn-primary">{t('profileSecurity')}</Link>
                      )}
                    </div>
                  );
                }
                return (
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    <button
                      type="button"
                      className="btn btn-sm btn-primary"
                      onClick={() => openViewModal(u)}
                    >
                      View
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm ${u.isActive ? 'btn-secondary' : 'btn-primary'}`}
                      onClick={() => setConfirmTarget(u)}
                    >
                      {u.isActive ? t('deactivate') : t('activate')}
                    </button>
                  </div>
                );
              },
            },
          ]}
        />
      </div>

      <Modal
        open={modalOpen}
        title="Create User"
        onClose={() => setModalOpen(false)}
        footer={(
          <>
            <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>{t('cancel')}</button>
            <button type="submit" form="create-user-form" className="btn btn-primary" disabled={saving}>{t('save')}</button>
          </>
        )}
      >
        <ErrorAlert error={formError} onDismiss={() => setFormError(null)} />
        <form id="create-user-form" onSubmit={handleCreate} className="form-grid">
          <FormField label={t('fullName')} error={formError?.validationErrors?.fullName}>
            <input className="form-input" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
          </FormField>
          <FormField label={t('username')} error={formError?.validationErrors?.username}>
            <input className="form-input" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} required />
          </FormField>
          <FormField label={t('password')} error={formError?.validationErrors?.password}>
            <input className="form-input" type="password" minLength={6} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required />
          </FormField>
          <FormField label={t('phoneNumber')} error={formError?.validationErrors?.phoneNumber}>
            <input className="form-input" value={form.phoneNumber} onChange={(e) => setForm({ ...form, phoneNumber: e.target.value })} />
          </FormField>
          <FormField label={t('email')} full error={formError?.validationErrors?.email}>
            <input className="form-input" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          </FormField>
          <ImageUploadField
            label={t('profilePhoto')}
            value={form.profilePhoto}
            onChange={(val) => setForm({ ...form, profilePhoto: val })}
            full
          />
          <FormField label="Roles" full error={formError?.validationErrors?.roles}>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
              {ALL_ROLES.map((role) => (
                <label key={role} style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                  <input
                    type="radio"
                    name="create-user-role"
                    checked={form.roles.includes(role)}
                    onChange={() => toggleRole(role)}
                  />
                  <span>{t(role)}</span>
                </label>
              ))}
            </div>
          </FormField>
        </form>
      </Modal>

      <Modal
        open={Boolean(editTarget)}
        title={
          modalMode === 'edit'
            ? `${t('editProfile')} — ${editTarget?.username || ''}`
            : modalMode === 'reset'
              ? `${t('resetPassword')} — ${editTarget?.username || ''}`
              : `${editTarget?.fullName || editTarget?.username || ''}`
        }
        onClose={() => setEditTarget(null)}
        footer={(() => {
          const isSuperAdminRow = (editTarget?.roles || []).includes('SUPER_ADMIN');
          if (modalMode === 'edit') {
            return (
              <>
                <button type="button" className="btn btn-secondary" onClick={() => setModalMode('view')}>{t('cancel')}</button>
                <button type="submit" form="edit-user-form" className="btn btn-primary" disabled={saving}>
                  {saving ? t('loading') : t('update')}
                </button>
              </>
            );
          }
          if (modalMode === 'reset') {
            return (
              <>
                <button type="button" className="btn btn-secondary" onClick={() => setModalMode('view')}>{t('cancel')}</button>
                <button type="submit" form="reset-user-pass-form" className="btn btn-primary" disabled={saving}>
                  {saving ? t('loading') : t('resetPassword')}
                </button>
              </>
            );
          }
          return (
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setEditTarget(null)}>{t('close')}</button>
              {isSuperAdminRow ? (
                editTarget?.id === currentUser?.userId && (
                  <Link to="/security" className="btn btn-primary">{t('profileSecurity')}</Link>
                )
              ) : (
                <>
                  <button
                    type="button"
                    className="btn btn-warning"
                    onClick={() => {
                      setEditError(null);
                      setEditForm((prev) => ({ ...prev, adminPassword: '', newPassword: '', confirmPassword: '' }));
                      setModalMode('reset');
                    }}
                  >
                    {t('resetPassword')}
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary"
                    onClick={() => {
                      setEditError(null);
                      setModalMode('edit');
                    }}
                  >
                    {t('edit')}
                  </button>
                </>
              )}
            </>
          );
        })()}
      >
        <ErrorAlert error={editError} onDismiss={() => setEditError(null)} />

        {modalMode === 'view' && editTarget && (
          <div style={{ display: 'grid', gap: 16 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap', paddingBottom: 12, borderBottom: '1px solid var(--border-color)' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <ImageThumb src={editTarget.profilePhoto} alt={editTarget.fullName} size={56} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 17 }}>{editTarget.fullName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>@{editTarget.username}</div>
                </div>
              </div>
              <StatusBadge
                value={editTarget.isActive ? 'ACTIVE' : 'INACTIVE'}
                label={editTarget.isActive ? t('active') : t('inactive')}
              />
            </div>

            <div className="grid-3">
              <div>
                <small style={{ color: 'var(--text-muted)' }}>{t('username')}</small>
                <div style={{ fontWeight: 600 }}>{editTarget.username}</div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>Role</small>
                <div style={{ marginTop: 4, display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                  {(editTarget.roles || []).map((r) => <StatusBadge key={r} value={r} label={t(r)} />)}
                </div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>{t('status')}</small>
                <div>{editTarget.isActive ? t('active') : t('inactive')}</div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>{t('phoneNumber')}</small>
                <div>{editTarget.phoneNumber || '—'}</div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>{t('email')}</small>
                <div>{editTarget.email || '—'}</div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>{t('photo')}</small>
                <div style={{ marginTop: 4 }}>
                  <ImageThumb src={editTarget.profilePhoto} alt={editTarget.fullName} size={44} />
                </div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>Created At</small>
                <div style={{ fontSize: 12.5 }}>{editTarget.createdAt || '—'}</div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>Updated At</small>
                <div style={{ fontSize: 12.5 }}>{editTarget.updatedAt || '—'}</div>
              </div>
            </div>
          </div>
        )}

        {modalMode === 'edit' && (
          <form id="edit-user-form" onSubmit={handleUpdateUser} className="form-grid">
            <FormField label={t('fullName')} error={editError?.validationErrors?.fullName}>
              <input className="form-input" value={editForm.fullName} onChange={(e) => setEditForm({ ...editForm, fullName: e.target.value })} required />
            </FormField>
            <FormField label={t('username')}>
              <input className="form-input" value={editTarget?.username || ''} disabled />
            </FormField>
            <FormField label={t('phoneNumber')} error={editError?.validationErrors?.phoneNumber}>
              <input className="form-input" value={editForm.phoneNumber} onChange={(e) => setEditForm({ ...editForm, phoneNumber: e.target.value })} />
            </FormField>
            <FormField label={t('email')} error={editError?.validationErrors?.email}>
              <input className="form-input" type="email" value={editForm.email} onChange={(e) => setEditForm({ ...editForm, email: e.target.value })} />
            </FormField>
            <ImageUploadField
              label={t('profilePhoto')}
              value={editForm.profilePhoto}
              onChange={(val) => setEditForm({ ...editForm, profilePhoto: val })}
              full
            />
            <FormField label="Roles" full error={editError?.validationErrors?.roles}>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
                {ALL_ROLES.map((role) => (
                  <label key={role} style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                    <input
                      type="radio"
                      name="edit-user-role"
                      checked={editForm.roles.includes(role)}
                      onChange={() => toggleEditRole(role)}
                    />
                    <span>{t(role)}</span>
                  </label>
                ))}
              </div>
            </FormField>
          </form>
        )}

        {modalMode === 'reset' && (
          <form id="reset-user-pass-form" onSubmit={handleResetUserPassword} style={{ display: 'grid', gap: 14 }}>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
              No user old password needed. Enter your Super Admin password to set a new password for{' '}
              <strong>{editTarget?.fullName}</strong> (<code>{editTarget?.username}</code>).
            </div>
            <FormField label={t('superAdminPassword')} error={editError?.validationErrors?.adminPassword}>
              <input
                className="form-input"
                type="password"
                value={editForm.adminPassword}
                onChange={(e) => setEditForm({ ...editForm, adminPassword: e.target.value })}
                placeholder="Enter your Super Admin password first..."
                required
              />
            </FormField>
            <FormField label={t('newPassword')} error={editError?.validationErrors?.newPassword}>
              <input
                className="form-input"
                type="password"
                minLength={6}
                maxLength={100}
                disabled={!editForm.adminPassword.trim()}
                value={editForm.newPassword}
                onChange={(e) => setEditForm({ ...editForm, newPassword: e.target.value })}
                placeholder={editForm.adminPassword.trim() ? 'New password (min 6 chars)' : 'Enter Super Admin password first'}
                required
              />
            </FormField>
            <FormField label={t('confirmPassword')}>
              <input
                className="form-input"
                type="password"
                minLength={6}
                maxLength={100}
                disabled={!editForm.adminPassword.trim()}
                value={editForm.confirmPassword}
                onChange={(e) => setEditForm({ ...editForm, confirmPassword: e.target.value })}
                placeholder="Confirm new password"
                required
              />
            </FormField>
          </form>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        title="Change User Status"
        message={`Are you sure you want to ${confirmTarget?.isActive ? 'deactivate' : 'activate'} ${confirmTarget?.username}?`}
        danger={Boolean(confirmTarget?.isActive)}
        loading={saving}
        onConfirm={handleToggleStatus}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}
