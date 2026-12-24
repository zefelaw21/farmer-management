import { useState } from 'react';
import { authApi } from '../services/api';
import { useAuth, useLanguage, useToast } from '../hooks/useApp';
import { ErrorAlert, FormField, PageHeader, StatusBadge } from '../components/CommonUi';
import { ImageThumb, ImageUploadField } from '../components/ImageField';

export function ProfileSecurityPage() {
  const { user, officerProfile, roles, updateProfile } = useAuth();
  const { t } = useLanguage();
  const toast = useToast();

  const [editing, setEditing] = useState(false);
  const [profileForm, setProfileForm] = useState({
    fullName: user?.fullName || '',
    username: user?.username || '',
    profilePhoto: user?.profilePhoto || '',
  });
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileError, setProfileError] = useState(null);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const startEdit = () => {
    setProfileForm({
      fullName: user?.fullName || '',
      username: user?.username || '',
      profilePhoto: user?.profilePhoto || '',
    });
    setProfileError(null);
    setEditing(true);
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSavingProfile(true);
    setProfileError(null);
    try {
      await updateProfile({
        fullName: profileForm.fullName.trim(),
        username: profileForm.username.trim(),
        profilePhoto: profileForm.profilePhoto.trim() || '',
      });
      toast.success('Profile updated successfully.');
      setEditing(false);
    } catch (err) {
      setProfileError(err);
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      setError('New password and confirmation do not match.');
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await authApi.changePassword({ currentPassword, newPassword });
      toast.success('Password updated successfully.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <PageHeader title={t('profileSecurity')} />

      <div className="grid-2">
        <div className="card profile-my-card">
          <div className="card-header">
            <h3 className="card-title">My Profile</h3>
            <button
              type="button"
              className={`btn btn-sm profile-edit-btn ${editing ? 'btn-secondary is-editing-hide-mobile' : 'btn-primary'}`}
              onClick={() => (editing ? setEditing(false) : startEdit())}
            >
              {editing ? t('cancel') : t('edit')}
            </button>
          </div>

          <ErrorAlert error={profileError} onDismiss={() => setProfileError(null)} />

          {editing ? (
            <form onSubmit={handleSaveProfile} style={{ display: 'grid', gap: 14 }}>
              <FormField label={t('fullName')} error={profileError?.validationErrors?.fullName}>
                <input
                  className="form-input"
                  value={profileForm.fullName}
                  onChange={(e) => setProfileForm({ ...profileForm, fullName: e.target.value })}
                  required
                />
              </FormField>
              <FormField label={t('username')} error={profileError?.validationErrors?.username}>
                <input
                  className="form-input"
                  value={profileForm.username}
                  onChange={(e) => setProfileForm({ ...profileForm, username: e.target.value })}
                  required
                />
              </FormField>
              <ImageUploadField
                label={t('profilePhoto')}
                value={profileForm.profilePhoto}
                onChange={(val) => setProfileForm({ ...profileForm, profilePhoto: val })}
              />
              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                Role and assignment cannot be altered here. Only Name, Username, Photo, and Password can be updated.
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="submit" className="btn btn-primary" disabled={savingProfile}>
                  {savingProfile ? t('loading') : t('save')}
                </button>
                <button type="button" className="btn btn-secondary" onClick={() => setEditing(false)}>
                  {t('cancel')}
                </button>
              </div>
            </form>
          ) : (
            <div style={{ display: 'grid', gap: 12 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                <ImageThumb src={user?.profilePhoto} alt={user?.fullName || user?.username} size={60} />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 16 }}>{user?.fullName}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>@{user?.username}</div>
                </div>
              </div>
              <div>
                <small style={{ color: 'var(--text-muted)' }}>Roles (Read-Only)</small>
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
                  {roles.map((r) => <StatusBadge key={r} value={r} label={t(r)} />)}
                </div>
              </div>
              {officerProfile && (
                <div>
                  <small style={{ color: 'var(--text-muted)' }}>Bank Assignment</small>
                  <div>{officerProfile.bankName} — {officerProfile.branchName} ({officerProfile.officerType})</div>
                </div>
              )}
            </div>
          )}
        </div>

        <div className="card">
          <div className="card-header"><h3 className="card-title">{t('changePassword')}</h3></div>
          <ErrorAlert error={error} onDismiss={() => setError(null)} />
          <form onSubmit={handleChangePassword} style={{ display: 'grid', gap: 14 }}>
            <FormField label={t('currentPassword')} error={error?.validationErrors?.currentPassword}>
              <input
                className="form-input"
                type="password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
              />
            </FormField>
            <FormField label={t('newPassword')} error={error?.validationErrors?.newPassword}>
              <input
                className="form-input"
                type="password"
                minLength={6}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
              />
            </FormField>
            <FormField label={t('confirmPassword')}>
              <input
                className="form-input"
                type="password"
                minLength={6}
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
              />
            </FormField>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? t('loading') : t('changePassword')}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
