import {
  FileCategory,
  FileCategoryItem,
  FileFilter,
  FileFilterItem,
} from '../models/file-view.model';

export const FILE_FILTERS: readonly FileFilterItem[] = [
  { id: FileFilter.All, icon: 'folder', label: 'Todos los archivos' },
  { id: FileFilter.Recent, icon: 'calendar', label: 'Recientes' },
  { id: FileFilter.Starred, icon: 'pin', label: 'Destacados' },
  { id: FileFilter.Shared, icon: 'users', label: 'Compartidos conmigo' },
  { id: FileFilter.Mine, icon: 'user', label: 'Mis archivos' },
];

export const FILE_CATEGORIES: readonly FileCategoryItem[] = [
  { id: FileCategory.Images, icon: 'file-preview', label: 'Imágenes' },
  { id: FileCategory.Documents, icon: 'files', label: 'Documentos' },
  { id: FileCategory.Design, icon: 'grid', label: 'Diseño' },
  { id: FileCategory.Videos, icon: 'video', label: 'Videos' },
  { id: FileCategory.Code, icon: 'file-type', label: 'Código' },
];
