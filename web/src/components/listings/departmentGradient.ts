/** Card banner per department (from CourseConnect's ProjectCard). */
const GRADIENTS: Record<string, string> = {
  cise: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  ece: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  education: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  bme: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
  cheme: 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
  cce: 'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  ees: 'linear-gradient(135deg, #30cfd0 0%, #330867 100%)',
  ise: 'linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%)',
  mse: 'linear-gradient(135deg, #ffecd2 0%, #fcb69f 100%)',
  mae: 'linear-gradient(135deg, #a1c4fd 0%, #c2e9fb 100%)',
};

export function departmentGradient(departmentId: string): string {
  return GRADIENTS[departmentId] ?? 'linear-gradient(135deg, #5A41D8 0%, #8B5CF6 100%)';
}
