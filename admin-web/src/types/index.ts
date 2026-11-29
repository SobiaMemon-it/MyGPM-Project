export interface Department {
  id: string;
  code: string;
  name: string;
}

export interface ClassEntity {
  id: string;
  department_id: string;
  name: string;
  semester: number;
  academic_year: string;
}

export interface Shift {
  id: string;
  class_id: string;
  name: string;
}

export interface ProvisioningMetadata {
  departments: Department[];
  classes: ClassEntity[];
  shifts: Shift[];
  stats: {
    total_students: number;
    total_departments: number;
    total_classes: number;
    active_sessions: number;
  };
}

export interface ProvisionedStudent {
  roll_number: string;
  enrollment_number: string;
  user_id: string;
  default_password: string;
  department: string;
  class_name: string;
  semester: number;
  shift_name: string;
  status: string;
}

export interface StudentListItem {
  student_id: string;
  profile_id: string;
  full_name: string;
  enrollment_number: string;
  email: string;
  roll_number: string;
  status: string;
  department_id: string;
  department_code: string;
  department_name: string;
  class_id: string;
  class_name: string;
  semester: number;
  academic_year: string;
  shift_id: string;
  shift_name: string;
}
