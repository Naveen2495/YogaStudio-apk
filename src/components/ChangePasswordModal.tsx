import React, { useState } from 'react';
import { X, KeyRound, Loader2, CheckCircle } from 'lucide-react';
import { setLocalStorage } from '../lib/storageSync';
import './ChangePasswordModal.css';

interface ChangePasswordModalProps {
  isOpen: boolean;
  onClose: () => void;
  userId: string;
}

const ChangePasswordModal: React.FC<ChangePasswordModalProps> = ({ isOpen, onClose, userId }) => {
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (newPassword.length < 6) {
      setError('Password must be at least 6 characters long.');
      return;
    }

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setIsSubmitting(true);

    try {

      // Update password in users array (syncs to Firestore via setLocalStorage)
      const storedUsers = localStorage.getItem('samyuktha_users');
      if (storedUsers) {
        const users = JSON.parse(storedUsers) as Array<{ id: string; password: string; [key: string]: unknown }>;
        const updatedUsers = users.map((user) => {
          if (user.id === userId) {
            return { ...user, password: newPassword };
          }
          return user;
        });
        // Use setLocalStorage to sync to Firestore
        setLocalStorage('samyuktha_users', updatedUsers);
      }

      setSuccess('Password updated successfully!');
      setTimeout(() => {
        onClose();
        setNewPassword('');
        setConfirmPassword('');
        setSuccess('');
      }, 2000);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Failed to update password.';
      setError(message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content change-password-modal">
        <div className="modal-header">
          <h2 className="modal-title d-flex align-center gap-2">
            <KeyRound size={20} className="text-brand" /> Change Password
          </h2>
          <button className="close-btn" onClick={onClose} disabled={isSubmitting}>
            <X size={24} />
          </button>
        </div>
        
        <form onSubmit={handleSubmit} className="p-4" style={{padding: '1.5rem'}}>
          {error && <div className="error-message mb-4">{error}</div>}
          {success && <div className="success-message mb-4"><CheckCircle size={16} /> {success}</div>}
          
          <div className="form-group">
            <label>New Password</label>
            <input 
              type="password" 
              className="input-field" 
              placeholder="Enter new password"
              value={newPassword}
              onChange={e => setNewPassword(e.target.value)}
              required
              disabled={isSubmitting || !!success}
            />
          </div>
          
          <div className="form-group mb-4">
            <label>Confirm New Password</label>
            <input 
              type="password" 
              className="input-field" 
              placeholder="Confirm new password"
              value={confirmPassword}
              onChange={e => setConfirmPassword(e.target.value)}
              required
              disabled={isSubmitting || !!success}
            />
          </div>
          
          <div className="modal-actions" style={{ marginTop: '1.5rem' }}>
            <button type="button" className="btn-secondary" onClick={onClose} disabled={isSubmitting || !!success}>
              Cancel
            </button>
            <button type="submit" className="btn-primary" disabled={isSubmitting || !!success}>
              {isSubmitting ? <><Loader2 size={16} className="spin" /> Updating...</> : 'Update Password'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ChangePasswordModal;
