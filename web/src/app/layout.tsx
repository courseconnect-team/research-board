import type { Metadata } from 'next';
import Providers from './providers';

export const metadata: Metadata = {
  title: 'Research Board',
  description: 'Find and apply to undergraduate and graduate research positions.',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
