import { useCallback, useEffect, useMemo, useState } from 'react';
import { supabase } from '../lib/supabase';
import type { ClassEntity, Department, ProvisioningMetadata, Shift } from '../types';

type Status = 'idle' | 'loading' | 'success' | 'error';

export function useProvisioningMetadata() {
  const [metadata, setMetadata] = useState<ProvisioningMetadata | null>(null);
  const [status, setStatus] = useState<Status>('loading');
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setStatus('loading');
    setError('');
    const { data, error: rpcError } = await supabase.rpc('admin_get_provisioning_metadata');
    if (rpcError) {
      setStatus('error');
      setError(rpcError.message);
      return;
    }
    setMetadata(data as ProvisioningMetadata);
    setStatus('success');
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  return { metadata, status, error, reload: load };
}

export function useProvisioningForm(metadata: ProvisioningMetadata | null) {
  const [prefix, setPrefix] = useState('SS');
  const [admissionYear, setAdmissionYear] = useState('24');
  const [departmentCode, setDepartmentCode] = useState('IF');
  const [startRoll, setStartRoll] = useState(1);
  const [endRoll, setEndRoll] = useState(10);
  const [semester, setSemester] = useState<number | ''>('');
  const [academicYearStart, setAcademicYearStart] = useState('');
  const [classId, setClassId] = useState('');
  const [shiftId, setShiftId] = useState('');
  const [status, setStatus] = useState<Status>('idle');
  const [error, setError] = useState('');
  const [result, setResult] = useState<any>(null);

  const departments = metadata?.departments ?? [];
  const classes = metadata?.classes ?? [];
  const shifts = metadata?.shifts ?? [];

  const selectedDepartment = useMemo(
    () => departments.find((d: Department) => d.code === departmentCode),
    [departments, departmentCode]
  );
  const filteredClasses = useMemo(
    () => classes.filter((c: ClassEntity) => !selectedDepartment || c.department_id === selectedDepartment.id),
    [classes, selectedDepartment]
  );
  const availableSemesters = useMemo(
    () => [...new Set(filteredClasses.map((c) => c.semester))].sort((a, b) => a - b),
    [filteredClasses]
  );
  const academicYearEnd = /^\d{4}$/.test(academicYearStart)
    ? String(Number(academicYearStart) + 1)
    : '';
  const filteredShifts = useMemo(
    () => shifts.filter((s: Shift) => s.class_id === classId),
    [shifts, classId]
  );

  useEffect(() => {
    if (!availableSemesters.includes(semester as number)) setSemester(availableSemesters[0] ?? '');
  }, [availableSemesters, semester]);
  useEffect(() => {
    const matchingClass = filteredClasses.find((c) => {
      const normalizedYear = c.academic_year.replace(/\s+/g, '');
      return c.semester === semester && (
        normalizedYear === `${academicYearStart}-${academicYearEnd}` ||
        normalizedYear === `${academicYearStart}-${academicYearEnd.slice(-2)}` ||
        normalizedYear === `${academicYearStart}to${academicYearEnd}`
      );
    });
    setClassId(matchingClass?.id ?? '');
  }, [filteredClasses, semester, academicYearStart, academicYearEnd]);
  useEffect(() => {
    if (!filteredShifts.some((s) => s.id === shiftId)) {
      const expectedShift = prefix.trim().toUpperCase().startsWith('F') ? 'first' : 'second';
      const matchingShift = filteredShifts.find((s) => s.name.toLowerCase().startsWith(expectedShift));
      setShiftId(matchingShift?.id ?? filteredShifts[0]?.id ?? '');
    }
  }, [filteredShifts, shiftId, prefix]);

  useEffect(() => {
    const expectedShift = prefix.trim().toUpperCase().startsWith('F') ? 'first' : 'second';
    const matchingShift = filteredShifts.find((s) => s.name.toLowerCase().startsWith(expectedShift));
    if (matchingShift) setShiftId(matchingShift.id);
  }, [prefix, filteredShifts]);

  const preview = `${prefix.toUpperCase()}${admissionYear}${departmentCode.toUpperCase()}${String(startRoll).padStart(3, '0')} — ${prefix.toUpperCase()}${admissionYear}${departmentCode.toUpperCase()}${String(endRoll).padStart(3, '0')}`;

  const submit = async () => {
    setError('');
    setResult(null);
    const normalizedPrefix = prefix.trim().toUpperCase();
    const normalizedYear = admissionYear.trim();
    const normalizedDepartment = departmentCode.trim().toUpperCase();
    if (!/^[A-Z]{2}$/.test(normalizedPrefix)) return setError('Prefix must contain exactly two letters, such as SS or FS.');
    if (!/^\d{2}$/.test(normalizedYear)) return setError('Admission year must contain exactly two digits, such as 24 or 25.');
    if (!/^[A-Z]{2,4}$/.test(normalizedDepartment)) return setError('Department code is invalid.');
    if (startRoll < 1 || endRoll < startRoll || endRoll - startRoll > 200) return setError('Use a valid range of up to 200 students.');
    if (!/^\d{4}$/.test(academicYearStart)) return setError('Enter the academic year start as four digits, for example 2026.');
    if (!classId) return setError(`No class exists for Semester ${semester}, Academic Year ${academicYearStart}-${academicYearEnd}. Create that academic class first.`);
    if (!shiftId) return setError('No matching shift exists for the selected prefix.');

    setStatus('loading');
    const { data, error: rpcError } = await supabase.rpc('admin_mass_provision_students', {
      p_prefix: normalizedPrefix,
      p_year: normalizedYear,
      p_dept_code: normalizedDepartment,
      p_start_roll: startRoll,
      p_end_roll: endRoll,
      p_class_id: classId,
      p_shift_id: shiftId,
      p_default_password: '123456',
      p_domain: 'mygpm.local'
    });
    if (rpcError) {
      setStatus('error');
      setError(rpcError.message);
      return;
    }
    setStatus('success');
    setResult(data);
  };

  return {
    prefix, setPrefix, admissionYear, setAdmissionYear, departmentCode, setDepartmentCode,
    startRoll, setStartRoll, endRoll, setEndRoll,
    semester, setSemester, academicYearStart, setAcademicYearStart, academicYearEnd,
    classId, shiftId, setShiftId,
    departments, availableSemesters, filteredShifts,
    preview, status, error, result, submit
  };
}
