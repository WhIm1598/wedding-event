import { useState } from 'react';
import { Outlet, useOutletContext } from 'react-router-dom';
import { Sidebar } from './Sidebar';
import { Header } from './Header';
import { ContractFormModal } from '@/features/contracts/ContractFormModal';
import { ChangePasswordModal } from '@/features/auth/ChangePasswordModal';
import { useAuth } from '@/contexts/AuthContext';

export interface LayoutContext {
  /** customer: filled in, from a customer's profile (CR-25) */
  openCreateContract: (customer?: { name: string; phone: string }) => void;
  /** bumps after a contract is created so pages can reload */
  contractsVersion: number;
}

export const useLayout = () => useOutletContext<LayoutContext>();

export function AppLayout() {
  const { user, logout } = useAuth();
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  const [isContractOpen, setIsContractOpen] = useState(false);
  const [contractCustomer, setContractCustomer] = useState<{ name: string; phone: string }>();
  const [contractsVersion, setContractsVersion] = useState(0);

  const context: LayoutContext = {
    openCreateContract: (customer) => {
      setContractCustomer(customer);
      setIsContractOpen(true);
    },
    contractsVersion,
  };

  // Every other API call answers 403 PASSWORD_CHANGE_REQUIRED until the temporary password is changed
  if (user?.mustChangePassword) {
    return (
      <div className="h-screen bg-slate-50">
        <ChangePasswordModal isOpen forced onClose={logout} />
      </div>
    );
  }

  return (
    <div className="flex h-screen bg-slate-50 overflow-hidden">
      {isMobileMenuOpen && (
        <div className="fixed inset-0 bg-slate-900/50 z-20 md:hidden backdrop-blur-sm" onClick={() => setIsMobileMenuOpen(false)} />
      )}

      <Sidebar isMobileOpen={isMobileMenuOpen} onClose={() => setIsMobileMenuOpen(false)} />

      <main className="flex-1 flex flex-col h-screen overflow-hidden relative">
        <Header onOpenMenu={() => setIsMobileMenuOpen(true)} onCreateContract={() => context.openCreateContract()} />
        <div className="flex-1 overflow-y-auto p-4 sm:p-6 lg:p-8 bg-slate-50/50">
          <div className="max-w-6xl mx-auto h-full">
            <Outlet context={context} />
          </div>
        </div>
      </main>

      <ContractFormModal
        key={contractCustomer?.phone}
        isOpen={isContractOpen}
        customer={contractCustomer}
        onClose={() => setIsContractOpen(false)}
        onSaved={() => setContractsVersion((v) => v + 1)}
      />
    </div>
  );
}
