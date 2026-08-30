import React, { useState, useRef } from 'react';
import { resumeService } from '../../services/resumeService.js';
import { Modal, Button, Alert } from '../common/index.js';
import { UploadCloud, FileText, CheckCircle2, X } from 'lucide-react';
import { ResumeResponse } from '../../types/resume.js';

export interface ResumeUploadModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: (newResume: ResumeResponse) => void;
}

const MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
const ACCEPTED_EXTENSIONS = ['.pdf', '.docx'];

export const ResumeUploadModal: React.FC<ResumeUploadModalProps> = ({
  isOpen,
  onClose,
  onSuccess,
}) => {
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [isUploading, setIsUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const resetState = () => {
    setSelectedFile(null);
    setIsDragging(false);
    setIsUploading(false);
    setError(null);
  };

  const handleClose = () => {
    resetState();
    onClose();
  };

  const validateFile = (file: File): boolean => {
    setError(null);
    const fileName = file.name.toLowerCase();
    const isValidExtension = ACCEPTED_EXTENSIONS.some((ext) => fileName.endsWith(ext));

    if (!isValidExtension) {
      setError('Invalid file format. Only .pdf and .docx documents are supported.');
      return false;
    }

    if (file.size > MAX_FILE_SIZE) {
      setError(`File size exceeds 5MB limit (${(file.size / (1024 * 1024)).toFixed(1)}MB).`);
      return false;
    }

    return true;
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const file = e.target.files[0];
      if (validateFile(file)) {
        setSelectedFile(file);
      }
    }
  };

  const handleDragOver = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDragging(true);
  };

  const handleDragLeave = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDragging(false);
  };

  const handleDrop = (e: React.DragEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDragging(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const file = e.dataTransfer.files[0];
      if (validateFile(file)) {
        setSelectedFile(file);
      }
    }
  };

  const handleUpload = async () => {
    if (!selectedFile) return;

    setIsUploading(true);
    setError(null);
    try {
      const resume = await resumeService.uploadResume(selectedFile);
      onSuccess(resume);
      handleClose();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message ||
          'Failed to upload and extract resume. Please check the file and try again.'
      );
    } finally {
      setIsUploading(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={handleClose}
      title="Upload Candidate Resume"
      subtitle="PDF or DOCX documents up to 5MB with automated AI text & skill extraction"
      maxWidth="lg"
      footer={
        <>
          <Button variant="outline" size="xs" onClick={handleClose} disabled={isUploading}>
            Cancel
          </Button>
          <Button
            variant="primary"
            size="xs"
            onClick={handleUpload}
            disabled={!selectedFile || isUploading}
            isLoading={isUploading}
            leftIcon={<UploadCloud className="w-3.5 h-3.5" />}
          >
            {isUploading ? 'Extracting & Analyzing...' : 'Upload & Analyze'}
          </Button>
        </>
      }
    >
      <div className="space-y-3.5">
        {error && (
          <Alert variant="error" onClose={() => setError(null)}>
            {error}
          </Alert>
        )}

        {/* Drag & Drop Zone */}
        <div
          onDragOver={handleDragOver}
          onDragLeave={handleDragLeave}
          onDrop={handleDrop}
          onClick={() => fileInputRef.current?.click()}
          className={`
            border-2 border-dashed rounded-lg p-6 text-center cursor-pointer transition-all duration-150 select-none
            ${
              isDragging
                ? 'border-zinc-900 bg-zinc-100/70 scale-[1.01]'
                : selectedFile
                ? 'border-emerald-400 bg-emerald-50/40'
                : 'border-zinc-300 hover:border-zinc-400 bg-zinc-50/50 hover:bg-zinc-50'
            }
          `}
        >
          <input
            type="file"
            ref={fileInputRef}
            onChange={handleFileChange}
            accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            className="hidden"
            id="resume-file-input"
          />

          <div className="flex flex-col items-center justify-center space-y-2.5">
            {selectedFile ? (
              <div className="w-10 h-10 rounded-lg bg-emerald-100 text-emerald-600 flex items-center justify-center shadow-sm">
                <CheckCircle2 className="w-5 h-5" />
              </div>
            ) : (
              <div className="w-10 h-10 rounded-lg bg-zinc-100 text-zinc-700 flex items-center justify-center shadow-subtle border border-zinc-200">
                <UploadCloud className="w-5 h-5" />
              </div>
            )}

            <div>
              {selectedFile ? (
                <div className="space-y-0.5">
                  <div className="flex items-center justify-center space-x-1.5 text-xs font-semibold text-zinc-900">
                    <FileText className="w-3.5 h-3.5 text-emerald-600" />
                    <span>{selectedFile.name}</span>
                  </div>
                  <p className="text-[11px] text-zinc-500 font-mono">
                    {(selectedFile.size / 1024).toFixed(1)} KB &bull; Ready for upload & parsing
                  </p>
                </div>
              ) : (
                <>
                  <p className="text-xs font-semibold text-zinc-900">
                    Click to browse or drag and drop your resume here
                  </p>
                  <p className="text-[11px] text-zinc-500 mt-0.5">
                    Supported formats: PDF, DOCX (Max 5MB)
                  </p>
                </>
              )}
            </div>
          </div>
        </div>

        {selectedFile && (
          <div className="flex items-center justify-between p-2.5 rounded-md bg-zinc-50 border border-zinc-200 text-xs text-zinc-700">
            <span className="flex items-center font-normal">
              <CheckCircle2 className="w-3.5 h-3.5 text-emerald-500 mr-2 shrink-0" />
              Document validated. Ready to trigger Apache PDFBox/POI text parsing.
            </span>
            <button
              onClick={(e) => {
                e.stopPropagation();
                setSelectedFile(null);
              }}
              className="text-zinc-400 hover:text-zinc-700 p-0.5 rounded hover:bg-zinc-200 transition-colors"
              title="Remove file"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}
      </div>
    </Modal>
  );
};
